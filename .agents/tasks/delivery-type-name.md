---
slug: delivery-type-name
branch: claude/delivery-type-name-7f5b7d
owner: claude
status: in-progress
started: 2026-12-15
---

## Goal

The package `delivery` of `server` identifies Protobuf types with `TypeName`, not with the
deprecated `TypeUrl`, and `CatchUpId.projection_type` holds a type name. This is slice 6 of
`core-client-type-name.md`. After it, no main code of `server` uses
`TypeUrl`.

## Plan

### 1. API changes

Each method is replaced. No deprecated twin stays.

| Before | After |
|--------|-------|
| `DeliveryStrategy.indexFor(Object, TypeUrl)`, protected, implemented by users | `DeliveryStrategy.indexFor(Object, TypeName)` |
| `DeliveryStrategy.determineIndex(Object, TypeUrl)` | `DeliveryStrategy.determineIndex(Object, TypeName)` |
| `Delivery.newInbox(TypeUrl, BoundedContextName)` | `Delivery.newInbox(TypeName, BoundedContextName)` |
| `Inbox.entityStateType(): TypeUrl`, `@Internal` | `Inbox.entityStateType(): TypeName` |
| `CatchUpStorage.readByType(TypeUrl)` | `CatchUpStorage.readByType(TypeName)` |
| `CatchUpAlreadyStartedException.projectionStateType(): TypeUrl` | `CatchUpAlreadyStartedException.projectionStateType(): TypeName` |

`Repository.initInbox()` and the constructor of `CatchUpStarter` call `entityStateType()`.

`CatchUpAlreadyStartedException` is `Serializable`, and the type of its field changes, so its
`serialVersionUID` changes too.

### 2. `CatchUpId.projection_type`

The field keeps its name and number, and holds a type name. It is a part of the record key of a
job. The plan of the slices said that a catch-up in progress during the upgrade is not found by its
new key. This is not so, because nothing creates the ID of an existing job again:

- `CatchUpStarter.start()` is the only place that creates a `CatchUpId`, with a new UUID.
- `CatchUpProcess` and `ShardMaintenanceProcess` copy the ID from the signal they handle, or
  from their state, to the signals they emit. `EntityLifecycle` copies it from `CatchUpStarted`.
- The places that compare whole IDs, or use them as keys, are `CatchUpStorage.readJob()`, the lookup
  of the process by the target of a message, `CatchUpProcess.findJob()`, and `CatchUpBaseline`. In
  each of them both sides come from stored jobs and signals, so they have the same form. The same
  goes for the values that contain the ID: `ShardMaintenanceId`, `InboxSignalId`, and the target in
  `DispatchingId`.
- The places that need the type take the name from the ID with `typeNameIn()`: `CatchUpMixin`, and
  so `CatchUpJobs`; `InboxDeliveries`; and now `CatchUpProcess`.
- `UniformAcrossAllShards` chooses the shard of a message to the process by the bytes of the ID,
  which do not change.

So a catch-up started before the upgrade goes on under its stored ID and completes. While it runs,
another catch-up of the same instances is refused, and once it completes, another one can start.
The check for a running catch-up does not look at the ID: it queries the column
`CatchUp.projection_type`.

One limitation stays from PR #1808, which changed this column from a URL to a name. A job requested
by a version before that PR has a URL in the column, so `readByType()` does not find it, and the
check does not refuse another catch-up. The job itself goes on. This slice changes nothing here.

The other direction does not work: an earlier version cannot read a type name in the ID. It handles
`CatchUpRequested`, then fails on `CatchUpStarted` with "Malformed type URL", and the job stays
`STARTED`. So servers that share the storages of the `Delivery` are upgraded together, and before
a rollback every catch-up has to complete.

### 3. Shards

- `UniformAcrossAllShards` does not use the type, so the index of an entity stays the same. A test
  checks it against literal values.
- A strategy of a user that takes the text of the type into account gets `acme.Task` instead of
  `p/acme.Task`. It may choose another shard for the same entity, so the messages left in the
  inboxes are in another shard than the new ones. A catch-up that has already sent its last events
  does not know the new shard, so live events held there wait for the next message in that shard.
  The description of the PR says to let every catch-up complete and to deliver every message first.
- `CatchUpProcess` gave the strategy the URL from the ID of the job, with the prefix stored in it,
  while the inbox gave it a URL with `p/`. For a strategy that uses the text, the process recorded
  the wrong shards as affected. With names, both give the same value.

### 4. Other checks

- The map near line 246 of `Delivery`, keyed by a `String`, is now `InboxDeliveries`, keyed by
  `TypeName` and the context. Only its doc is outdated.
- `InboxDeliveries` has its own names of the two process types. It uses the constants `TYPE` of
  the processes instead.
- `TypeName.toJavaClass()` is not deprecated. It throws `UnknownTypeException`, as the method of
  `TypeUrl` does, which called the same code.
- Fixtures and tests of `delivery` move to `TypeName`. `jobStatuses()` is checked by hand where a
  test expects no jobs.

### 5. Tests

- `StoredCatchUpIdIgTest`, new: a stored job with each form of the type in its ID (a plain name,
  `p/`, `type.spine.io/`, `type.googleapis.com/`) blocks another catch-up, completes under the same
  ID, records the shards of its instances, and lets the next catch-up start. The ID of the next one
  has a plain name.
- `UniformAcrossAllShardsSpec`, new: literal indexes of entities with IDs of several types.

### 6. Version, build, PR

- `2.0.0-SNAPSHOT.1060`: breaking; the base branch has `.1050`.
- `./gradlew clean build dokkaGenerate` with Corretto 17 and an empty local Maven repository,
  then `pre-pr`.
- The PR is stacked on the branch of slice 5. No auto-merge.

## Sibling repositories

`gcloud-jvm`, `jdbc-storage`, `delivery`, `core-jvm-compiler`, `validation`, and `testlib` do not
use the changed methods on `origin/master`. `jdbc-storage` extends `CatchUpStorageTest`, which does
not expose the type to its subclasses.

`spine-ts` has its own copy of `CatchUpId` in its `.proto` files, and no code that uses it.
