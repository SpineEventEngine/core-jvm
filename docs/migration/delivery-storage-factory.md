# The storage factory of a `Delivery` is required

This guide tells you what changes when you upgrade to `2.0.0-SNAPSHOT.1070`. A `Delivery` no longer
falls back to in-memory storages when it has no `StorageFactory`. Code that creates a `Delivery`
with `Delivery.newBuilder()` needs the changes below. If your application uses the default
`Delivery` of its `ServerEnvironment`, nothing changes for it: outside of tests, an application
could not be built without a storage factory before either.

Since `2.0.0-SNAPSHOT.1080`, the builder also needs a work registry. The samples below do not
set it; see [The work registry of a `Delivery` is required](delivery-work-registry.md).

## What changed, in one paragraph

A `Delivery` keeps the messages to deliver in an `InboxStorage`, and the catch-up jobs in
a `CatchUpStorage`. `Delivery.newBuilder()` used to take a `StorageFactory` or `null`, and `null`
meant in-memory storages. Such storages are suitable only for tests and local development. If
an application runs on several nodes, a node with an in-memory `CatchUpStorage` does not know
of the catch-ups started on the other nodes. It could deliver live events to a projection in
the middle of its catch-up. Now `newBuilder()` takes only the `NodeId`, and the builder has
a setter for the factory. If a storage is missing, and there is no factory to create it, `build()`
throws an exception.

## At a glance

| Area | Before | After |
|------|--------|-------|
| `Delivery.newBuilder()` | takes a `NodeId`, and a `StorageFactory` or `null` | takes a `NodeId` |
| `DeliveryBuilder.setStorageFactory()`, `getStorageFactory()`, `hasStorageFactory()` | — | new |
| `DeliveryBuilder.build()` without a storage and a factory to create it | creates the storage in memory | throws `IllegalStateException` |
| `Delivery.local()`, `localAsync()`, `direct()` | take a `NodeId`, and a `StorageFactory` or `null` | take a `NodeId` and a `StorageFactory` |
| `ServerEnvironment.delivery()` outside of `Tests`, with neither a `Delivery` nor a storage factory configured | returns a `Delivery` with in-memory storages | throws `IllegalStateException` |

## 1. Pass the storage factory to the builder

Move the second argument of `newBuilder()` to `setStorageFactory()`. In Kotlin:

```kotlin
// Before.
val delivery = Delivery.newBuilder(nodeId, storageFactory)
    .setStrategy(UniformAcrossAllShards.forNumber(10))
    .build()

// After.
val delivery = Delivery.newBuilder(nodeId)
    .setStorageFactory(storageFactory)
    .setStrategy(UniformAcrossAllShards.forNumber(10))
    .build()
```

In Java:

```java
// Before.
var delivery = Delivery.newBuilder(nodeId, storageFactory)
        .setStrategy(UniformAcrossAllShards.forNumber(10))
        .build();

// After.
var delivery = Delivery.newBuilder(nodeId)
        .setStorageFactory(storageFactory)
        .setStrategy(UniformAcrossAllShards.forNumber(10))
        .build();
```

If you upgrade from a version before `2.0.0-SNAPSHOT.670`, `newBuilder()` took no arguments. Pass
the identifier of the server node on which the `Delivery` runs, and set the storage factory.

## 2. Replace `null` with a real factory

If your code passed `null`, its `Delivery` worked with in-memory storages. Choose what it needs:

- In production, pass the factory that you configure for the `ServerEnvironment`. It must create
  storages that all the nodes of the application share.
- In a test, pass `InMemoryStorageFactory.newInstance()`.

The same goes for `Delivery.local()`, `localAsync()`, and `direct()`.

## 3. Set both storages if you have no factory

The factory creates only the storages that you do not set. If you set both the `InboxStorage` and
the `CatchUpStorage`, the builder needs no factory:

```kotlin
val delivery = Delivery.newBuilder(nodeId)
    .setInboxStorage(inboxStorage)
    .setCatchUpStorage(catchUpStorage)
    .build()
```

If you set only one of them, also call `setStorageFactory()`. Otherwise, `build()` throws
an `IllegalStateException` that names the missing storage.
