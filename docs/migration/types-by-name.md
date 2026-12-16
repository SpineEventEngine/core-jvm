# Protobuf types are identified by name

This guide tells you what changes when you upgrade from a version before `2.0.0-SNAPSHOT.1000` to
`2.0.0-SNAPSHOT.1061` or later. The framework now identifies a Protobuf type by its full name,
such as `acme.tasks.Task`, and no longer uses type URLs, such as `type.spine.io/acme.tasks.Task`.
Code that calls the changed methods needs the changes below. Some of it still compiles but
no longer works: see [section 2](#2-find-the-code-that-still-compiles-but-no-longer-works).
Read [Before you deploy](#before-you-deploy) even if your code needs no changes.

## What changed, in short

A type URL is a prefix and a type name, with a slash between them. Protobuf tells types apart by
their full names, so the prefix adds nothing. But the framework compared whole URLs. Two values
that named one type with different prefixes did not match.

Now only the name counts:

- Base ignores the prefix since `2.0.0-SNAPSHOT.475` ([base-libraries#981][base-981]). The class
  `TypeUrl` is deprecated in favor of `TypeName`.
- Packed messages get the short prefix `p`, as in `p/acme.tasks.Task`.
- The API of the framework takes and returns `TypeName`, and its own Protobuf fields hold
  type names.

The only type URL left is the `type_url` field of `google.protobuf.Any`, which belongs to Protobuf.

## At a glance

| Area | Before | After |
|------|--------|-------|
| `Signal.enclosedTypeUrl()` | returns a `TypeUrl` | **removed**; use `enclosedTypeName()` |
| `Target.type()`, `Query.targetType()` | return a `TypeUrl` | return a `TypeName` |
| `Subscription.targetTypes()` | returns a set of `TypeUrl` | returns a set of `TypeName` |
| `EventEnvelope.typeUrl()` | returns a `TypeUrl` | **removed**; use `messageTypeName()` |
| `EventClass.from(TypeUrl)` | takes a `TypeUrl` | **removed**; use `EventClass.from(TypeName)` |
| `Stand.exposedTypes()`, `exposedAggregateTypes()` | return a set of `TypeUrl` | return a set of `TypeName` |
| `Repository.entityStateType()` | returns a `TypeUrl` | returns a `TypeName` |
| `EntityClass.stateTypeUrl()` | returns a `TypeUrl` | **removed**; use `stateType().name()` |
| `StorageConverter`: the constructor, `entityStateType()` | take and return a `TypeUrl` | take and return a `TypeName` |
| `DeliveryStrategy.indexFor()`, `determineIndex()` | take a `TypeUrl` | take a `TypeName` |
| `CatchUpStorage.readByType()` | takes a `TypeUrl` | takes a `TypeName` |
| `CatchUpAlreadyStartedException.projectionStateType()` | returns a `TypeUrl` | returns a `TypeName` |
| `MessageChannel.targetType()` | returns a `TypeUrl` | returns a `TypeName` |
| `MessageChannel.channelIdFor()` | takes a `TypeUrl` | takes a `TypeName` |
| `ExternalEventType.asMessageClass()` | returns a class | **removed**; use `asTypeName()`, and then `toMessageClass()` |
| `HistoryColumns.entity_id` | a column of packed IDs, `Any` | a column of `String`: the ID in the compact JSON form |
| `StorageSpec.of()`, deprecated | takes a `TypeUrl` | takes a `TypeName` |
| `StorageSpec.entityStateUrl()`, deprecated | returns a `TypeUrl` | **renamed** to `entityStateType()`, returns a `TypeName` |
| The option `(type_url_prefix)` in `.proto` files | sets the prefix | has no effect |
| Two types with one full name, declared in different files | not reported | an `IllegalStateException` that names both |

## 1. Replace `TypeUrl` with `TypeName`

Create a `TypeName` from what you have at hand. In Java:

```java
// Before.
var type = TypeUrl.of(Task.class);
var ofMessage = event.enclosedTypeUrl();
var packed = TypeUrl.ofEnclosed(any);

// After.
var type = TypeName.of(Task.class);
var ofMessage = event.enclosedTypeName();
var packed = TypeName.ofEnclosed(any);
```

In Kotlin, the calls are the same.

If you called `TypeUrl.getMessageClass()`, call `TypeName.toMessageClass()`.

Other methods of `base` that take or return a `TypeUrl` are deprecated, and the documentation
of each one names its replacement. For example, `MessageClass.typeUrl()` becomes `typeName()`.

## 2. Find the code that still compiles but no longer works

A method such as `Query.targetType()` kept its name and now returns a `TypeName`. If you compare its
result with a `TypeUrl`, the two are never equal. Often the compiler does not tell you so.

```java
var typeUrl = TypeUrl.of(Task.class);

// Each of these compiles, and is now always `false`.
query.targetType().equals(typeUrl);
stand.exposedTypes().contains(typeUrl);

// This one is now always `null`.
handlersByType.get(typeUrl); // `Map<TypeName, Handler>`
```

Use a `TypeName` on both sides:

```java
var type = TypeName.of(Task.class);

query.targetType().equals(type);
stand.exposedTypes().contains(type);
handlersByType.get(type);
```

What you can expect from the compiler:

| Code | Java | Java with Error Prone | Kotlin |
|------|------|-----------------------|--------|
| `equals()`, or `==` in Kotlin | compiles | a warning | compiles |
| `contains()` and `get()` of collections, or `in` and `[]` in Kotlin | compiles | an error | an error |
| `isNotEqualTo()`, `doesNotContain()` of Truth | compiles | a warning | compiles |
| `shouldNotBe`, `shouldNotContain` of Kotest | | | compiles |

So search your code for `TypeUrl`. Then search for `typeUrl` and `url()`, because `var` and chains
of calls hide the type. The deprecation warnings of the compiler help too.

Two more cases have no `TypeUrl` in the code at all:

- **The text of a type.** `query.targetType().value()` compiles, and returns `acme.tasks.Task`
  instead of `type.spine.io/acme.tasks.Task`. Check the code that logs this text, stores it,
  splits it at the slash, or compares it with a constant.
- **Tests that expect a type to be absent.** A check such as `names shouldNotContain typeUrl`
  or `assertThat(names).doesNotContain(typeUrl)` now always passes, whatever `names` has. The same
  goes for a list of strings checked for a type URL. Change the expected value to a type name,
  and make sure that the test can still fail.

## 3. Compare packed messages by the type name

A message packed by this version has the type URL `p/acme.tasks.Task`. Messages that are already
stored, and those sent by earlier clients, have other prefixes, such as `type.spine.io` and
`type.googleapis.com`. The framework reads all of them. Check your own code, clients in other
languages included:

- If it compares `Any.type_url` with a string, compare only the part after the last slash. On
  the JVM, `TypeName.ofEnclosed(any)` gives this part.
- If it compares whole `Any` messages, or uses them as keys, unpack them first. Two `Any`s with
  the same content and different prefixes are not equal.

## 4. Rename the fields

The fields below now hold type names, and have the same numbers as before. So binary data written
earlier can still be read.

| Field | Change |
|-------|--------|
| `MessageId.type_url` | renamed to `type_name` |
| `ExternalEventType.type_url` | renamed to `type_name` |
| `Target.type` | keeps its name |
| `ChannelId.target_type` | keeps its name |
| `CatchUpId.projection_type` | keeps its name |

The same rename applies to the internal messages of the framework. If you read such messages, for
example, from a storage, use `type_name`.

A message stored before the upgrade, or sent by an earlier client, still has a type URL in such
a field. The framework reads both forms. If your code reads the text of the field, take the part
after the last slash, or the whole text if it has no slash. Clients in other languages need
the same rule for the targets and the message IDs that they read.

The new names show up in several places:

- **Generated code.** For example, `getTypeUrl()` of a `MessageId` is now `getTypeName()`. The old
  calls do not compile.
- **JSON.** The key is `typeName` instead of `typeUrl`. The framework parses JSON
  written earlier without an error, but skips the old key and leaves the type empty.
- **`@Where` and other filters.** A path that goes through a `MessageId` changes, for example,
  from `last_message.type_url` to `last_message.type_name`. The expected value changes too,
  from a type URL to a type name:

  ```java
  // Before.
  @Where(field = "last_message.type_url", equals = "type.spine.io/acme.tasks.Task")

  // After.
  @Where(field = "last_message.type_name", equals = "acme.tasks.Task")
  ```

  If you keep the old path, the framework reports that the message has no such field. If you change
  the path and keep the old value, there is no error, but the filter misses all the new events.

  `@Where` compares the text as it is, and the stored events do not change. So with the new path,
  each value matches its own part of the events:

  | Value in `equals` | Events recorded before the upgrade | Events recorded after it |
  |-------------------|------------------------------------|--------------------------|
  | `type.spine.io/acme.tasks.Task` | match | do not match |
  | `acme.tasks.Task` | do not match | match |

  New events need the type name. A catch-up also reads the events recorded before the upgrade. If
  a projection needs both, give it two methods with the same path: one with the type name, and one
  with the type URL.

## 5. Update your own `DeliveryStrategy`

Skip this section if you use `UniformAcrossAllShards`, with one shard or with many. It does not
depend on the type, so every entity stays in its shard.

Change the type of the second parameter of `indexFor()` to `TypeName`:

```java
@Override
protected ShardIndex indexFor(Object entityId, TypeName entityStateType) {
    return entityStateType.equals(REPORT)
           ? reportShard
           : shardOf(entityId);
}
```

Here, `REPORT` is `TypeName.of(Report.class)`, and `shardOf()` is a method of the strategy. If
`REPORT` stays a `TypeUrl`, the code compiles, and no entity gets to `reportShard`.

Then look at how the strategy uses the type:

- **It ignores the type, or compares it with known types.** The shards stay the same.
- **It uses the text or the hash code of the type.** Both are different now, because the prefix is
  gone. So an entity may get another shard than before. The messages that are already in the
  old shard stay there. Then two nodes may deliver messages to one entity at the same time.
  To avoid this, let the `Delivery` deliver every message before you upgrade.

## 6. Update your own storage and transport

Skip this section if you do not extend these parts of the framework.

- **`StorageConverter`.** Your converter passes a `TypeName` to the constructor of the base
  class. `Repository.entityStateType()` returns it.
- **Storages.** The `entity_id` column of the event journal and of the state history is now
  a `String`. It holds the ID in the compact JSON form, without its type.
- **`TransportFactory`.** The field `target_type` of a `ChannelId` was
  `type.spine.io/acme.tasks.TaskCreated`, and is now `acme.tasks.TaskCreated`. If you name queues
  or topics after it, they get new names. Nothing reads the old queues after the upgrade, so
  let the servers handle all the messages in them before it.

## 7. Clean up the `.proto` files

Remove `option (type_url_prefix) = "…";` from your `.proto` files. The option is deprecated, and
has no effect. If a file imports `spine/options.proto` only for this option, remove the import too.

If two of your types have the same full name, rename one of them, or change its package. With Base
`2.0.0-SNAPSHOT.475` or later, the application fails with an error that names both types and their
files. Different prefixes do not make such types different.

## 8. Check how you handle refused requests

The client gets another `ErrorCase` for a type without a slash, such as `nonsense`. An empty type
still gives `INVALID_REQUEST`.

| Request | Before | After |
|---------|--------|-------|
| A query or a topic whose target has the plain name of a known type, such as `acme.tasks.Task` | `INVALID_REQUEST` | is served |
| A query or a topic whose target has an unknown type without a slash | `INVALID_REQUEST` | `UNSUPPORTED_REQUEST` |
| A command or an Application Query whose packed message has a type URL without a slash | `INVALID_REQUEST` | `UNSUPPORTED_REQUEST` |

The last row is the same for known and unknown types. Protobuf requires a slash in the type URL of
a packed message, and the message cannot be unpacked without it.

One more change is on the server. An `EventFilter` with an unknown type used to fail with
`UnknownTypeException` when the events were read. Now it matches no events.

## 9. Update the telemetry queries

The attributes `spine.entity.type` and `spine.signal.type`, which `spine-server-otel` adds to
each span, hold type names. A query or an alert that looks for `type.spine.io/acme.tasks.Task`
finds only the spans recorded before the upgrade. Look for `acme.tasks.Task` instead.

## What happens to the stored data

There is no migration of the stored data. This is what the new version does with the data written
before the upgrade:

| Data | After the upgrade |
|------|-------------------|
| Events in the event store | found by their type as before; the type column already held type names |
| Entity states | read as before |
| Messages in the inboxes | delivered as before |
| Catch-ups in progress | go on and complete, but do not prevent another catch-up of the same projections |
| The event journal and the state history of entities | stay in the storage, and **are not found** |

The history of each entity starts empty, and grows again as the entity handles new signals. This
affects:

- `eventHistoryBackward()`, `stateHistoryBackward()`, and `stateAt()`, which do not return what was
  recorded before the upgrade;
- the double-dispatch guard of an aggregate repository, if you turned it on
  with `useDoubleDispatchGuard()`. The guard does not recognize a signal handled before
  the upgrade. If such a signal is sent to the aggregate again, the aggregate may handle it twice.

Do not rely on the deduplication window of the `Delivery` to replace the guard. After a restart,
the `Delivery` finds a repeated message only if it reads the message and the delivered original in
the same page. If a repeated signal would do harm, let the servers handle all the signals before
you stop them, and do not send the handled ones again after the upgrade. Where you cannot ensure
this, make the aggregate check its state before it handles the signal.

With the JDBC or the Datastore storage, truncating the state history does not delete the states
recorded before the upgrade. If you record the state history, drop the old data while the servers
are stopped for the upgrade. In JDBC, it is a table. In Datastore, it is a kind.

## Before you deploy

1. **Let every catch-up complete.** Starting a catch-up while another one of the same projections
   is running throws `CatchUpAlreadyStartedException`. This check does not see the catch-ups
   requested before the upgrade.
2. **Let the `Delivery` deliver every message**, if your own `DeliveryStrategy` uses the text or
   the hash code of the type. See [section 5](#5-update-your-own-deliverystrategy).
3. **Empty the queues of your transport**, if their names depend on `ChannelId`. See
   [section 6](#6-update-your-own-storage-and-transport).
4. **Upgrade together all the servers that share a storage, an inbox, or a transport.** Stop all of
   them, and then start the new version. Earlier and new servers do not work side by side:
   - **A shared inbox.** An earlier server fails to deliver the messages written by a new one.
   - **A shared storage of catch-ups.** Once a new server requests a catch-up, an earlier server
     fails to deliver any messages.
   - **A shared transport.** The servers do not get each other's events, because their channels
     have different IDs.
5. **Upgrade the clients after the servers.** A new server understands earlier clients. An earlier
   server refuses the queries and the topics of a new client with `INVALID_REQUEST`.

## Before you roll back

An earlier version cannot read what the new one wrote, so prepare the data while the new version
is still running:

1. Roll back the clients first.
2. Let every catch-up complete, let the `Delivery` deliver every message, and empty the queues of
   the transport.
3. Stop all the servers.
4. Delete all the records of two storages of the `Delivery`. An earlier version fails to deliver
   messages if it reads a record written by the new one.
   - **`CatchUpStorage`.** The jobs of completed catch-ups stay in this storage. By default,
     your `StorageFactory` creates it with `createCatchUpStorage(false)`.
   - **`InboxStorage`.** Delivered messages stay in this storage at least until the deduplication
     window ends. Some messages delivered by a catch-up stay there even without the window.
     By default, your `StorageFactory` creates this storage with `createInboxStorage(false)`.
     Before you delete the records, make sure that every message is delivered. Otherwise, you lose
     the messages that are not.
5. Start the earlier version. It does not recognize the signals that the new version handled,
   so do not send them again.

The event journal and the state history recorded by the new version are not found by the
earlier one.

[base-981]: https://github.com/SpineEventEngine/base-libraries/pull/981
