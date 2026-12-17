# The work registry of a `Delivery` is required

This guide tells you what changes when you upgrade to `2.0.0-SNAPSHOT.1080`. A `Delivery` no longer
falls back to an in-memory `ShardedWorkRegistry`. Code that creates a `Delivery` with
`Delivery.newBuilder()` and does not call `setWorkRegistry()` needs the change below. If your
application uses the default `Delivery` of its `ServerEnvironment`, it works as before, but logs
a new warning outside of tests; see section 3.

## What changed, in one paragraph

A `Delivery` picks up a shard in a `ShardedWorkRegistry` before delivering the messages from it.
The registry works as a lock: while one node delivers a shard, the others cannot pick it up.
`DeliveryBuilder.build()` used to create an `InMemoryShardedWorkRegistry` if no registry was set.
Such a registry locks the shards only for its own node. If several nodes shared an `InboxStorage`,
each of them had a lock of its own, and two nodes could deliver one shard at the same time.
A message was then handled twice, or a change of an entity was lost, with no error. Now `build()`
throws an exception if the registry is not set.

## At a glance

| Area | Before | After |
|------|--------|-------|
| `DeliveryBuilder.build()` without a work registry | creates an `InMemoryShardedWorkRegistry` | throws `IllegalStateException` |
| `Delivery.local()`, `localAsync()`, `direct()` | use an `InMemoryShardedWorkRegistry` | the same |
| `ServerEnvironment.delivery()` outside of `Tests`, with no `Delivery` configured | returns `Delivery.local()` | returns `Delivery.local()`, and logs a warning |

## 1. Set the registry for an application on one node

If your application runs on a single node, set the registry that the builder created for you before.
The same goes for tests. In Kotlin:

```kotlin
// Before.
val delivery = Delivery.newBuilder(nodeId)
    .setStorageFactory(storageFactory)
    .build()

// After.
val delivery = Delivery.newBuilder(nodeId)
    .setStorageFactory(storageFactory)
    .setWorkRegistry(InMemoryShardedWorkRegistry())
    .build()
```

In Java:

```java
// Before.
var delivery = Delivery.newBuilder(nodeId)
        .setStorageFactory(storageFactory)
        .build();

// After.
var delivery = Delivery.newBuilder(nodeId)
        .setStorageFactory(storageFactory)
        .setWorkRegistry(new InMemoryShardedWorkRegistry())
        .build();
```

## 2. Share the registry between several nodes

If your application runs on several nodes, they must share the registry, as they share the storages.
Choose the registry that fits your setup:

- `JdbcShardedWorkRegistry` of `jdbc-storage`, with the caveat below;
- `DsShardedWorkRegistry` of `gcloud-jvm`, for Google Cloud Datastore;
- the registry of the Delivery Server. Its `DeliveryBootstrapper` sets the registry for you.

**A caveat about `JdbcShardedWorkRegistry`.** To pick up a shard, this registry reads the session
of the shard, writes a new one, and reads it again to see which node holds the shard. These steps
do not run in one transaction. If two nodes pick up one shard at almost the same moment, both can
succeed, and then both deliver the shard. This follows from the code; we have not reproduced it.

The other two registries pick up a shard in a single atomic step. Choose one of them if two nodes
must never deliver one shard. Even so, `JdbcShardedWorkRegistry` is safer than
an `InMemoryShardedWorkRegistry` on each node, which never sees what the other nodes have picked up.

All these registries keep the sessions outside of the node, so a session outlives the node that
started it. If a node crashes while it delivers a shard, the shard stays picked up, and no node can
deliver it. The framework does not release such sessions. Call `releaseExpiredSessions()` of
the registry from time to time. The Delivery Server can do it for you if you set its
`SHARD_PROCESSING_TIMEOUT` environment variable, which is in seconds. It is not set by default.

In both cases, the period counts from the moment the shard was picked up. Choose a period longer
than your longest delivery run. Otherwise, a shard is released while a node still delivers it.

## 3. Check the new warning

If no `Delivery` is configured for the current type of environment, the `ServerEnvironment` still
creates a local one. Outside of `Tests`, it now logs a warning, once for each type of environment.

- If your application runs on several nodes, configure a `Delivery` with a registry they share.
- If it runs on a single node, configure the local `Delivery` yourself to turn the warning off.

The local `Delivery` needs the identifier of the server node. Any unique value works, such as
`nodeId { value = Identifier.newUuid() }` in Kotlin, or
`NodeId.newBuilder().setValue(Identifier.newUuid()).build()` in Java.

In Kotlin:

```kotlin
val environment = serverEnvironment {
    under<Production> {
        use(storageFactory)
        use(Delivery.local(nodeId, storageFactory))
    }
}
```

In Java:

```java
var environment = ServerEnvironment.newBuilder()
        .under(Production.class, env -> {
            env.use(storageFactory);
            env.use(Delivery.local(nodeId, storageFactory));
        })
        .build();
```
