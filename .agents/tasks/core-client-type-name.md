---
slug: core-client-type-name
branch: claude/core-client-type-name-45f563
owner: claude
status: in-progress
started: 2026-12-15
---

## Goal

`core` and `client` identify Protobuf types with `TypeName`, not with the deprecated
`TypeUrl`, and the fields they define hold type names, not type URLs. This is the first
slice of "PR 3+" in `event-type-url-column.md`.

At the end of all the slices, the only type URL in core-jvm is the field
`google.protobuf.Any.type_url`, which belongs to Protobuf.

## Context

- PR #1808 renamed `InboxId.type_url` to `type_name`. `MessageId.type_url` is another field,
  and this slice renames it.
- Continuing to write `p/<type name>` into our fields, instead of a plain type name, would
  keep no compatibility. Earlier versions wrote `type.spine.io/<type name>`, so a reader that
  compares whole strings, as `spine-ts` does, already fails on the `p/` prefix.
- What has to stay is reading: clients and stored records have type URLs with
  earlier prefixes. `typeNameIn()` reads both a URL and a name.
- The values of the `string` fields are in scope. The task first left them out, but on
  2026-12-15 the owner asked why the notion of a type URL cannot go entirely.

## Plan

### 1. API changes

Each method is replaced. No deprecated twin stays.

| Before | After |
|--------|-------|
| `Signal.enclosedTypeUrl(): TypeUrl` | `Signal.enclosedTypeName(): TypeName` |
| `Target.type(): TypeUrl` | `Target.type(): TypeName` |
| `Query.targetType(): TypeUrl` | `Query.targetType(): TypeName` |
| `Subscription.targetTypes(): ImmutableSet<TypeUrl>` | `Subscription.targetTypes(): ImmutableSet<TypeName>` |
| `EntityLifecycleEvent.entityType(): TypeUrl` (System, `@Internal`) | `EntityLifecycleEvent.entityType(): TypeName` |

The last four keep their names, because the names do not mention a URL. `Set.contains()`
and `equals()` with a `TypeUrl` argument still compile, and are always false. The PR
description says so, and the callers in this repository are checked by hand.

### 2. Fields

| Field | Change |
|-------|--------|
| `MessageId.type_url` | renamed to `type_name`, holds a type name |
| `Target.type` | keeps its name, holds a type name |
| `type_url` in the System `command_log`, `command_log_events`, `diagnostic_events`, `query_events`, and `subscription_events` | renamed to `type_name`, holds a type name |

The field numbers stay, so the binary records stored earlier can be read. The readers use
`typeNameIn()`. The System messages are included because their values come from the methods
in the table above. Without them, this PR would need a new helper that builds type URLs.

Paths in text change too: `entity.type_url` in `StateSubscriberMethod`, and any `@Where`
in the user code that names `type_url` of a `MessageId`.

### 3. Shared helper and callers

`TypeUrlFields.kt` moves with `git mv` from `server` to `core` (`io.spine.core`), with its
spec. Its functions become `public` and `@Internal`, because Kotlin `internal` does not
cross modules. `client` and `server` then use one copy. `base` is not the place: it has no
parser of type URL strings on purpose. `withStandardPrefix()` stays in `server`, its only user.

Seven places pass a type to a `server` API that still takes a `TypeUrl`:
`SubscriptionService` (2), `QueryService`, `Stand.processorFor()`, `EventUpdateHandler`,
`AbstractTargetValidator`, and `ThirdPartyPublisher`. They use one temporary `internal`
function, `TypeName.toTypeUrl()`, in `server`. Slice 4 removes it. `TypeName.toUrl()`
of `base` is not used: it is deprecated, and throws for a type unknown to the server.

No conversion is needed in these places:

- `EventClass.from(Event)` calls `from(event.type())`.
- The `internal` constructor of `RefusedReadException` takes a `TypeName`.
- `AbstractTargetValidator.getTypeOf()` repeats `Target.type()`, and goes away. Otherwise
  a plain name would pass `QueryService` and fail in the `Stand` with `INTERNAL_ERROR`.
- `EventUpdateHandler` and `AbstractEntityUpdateHandler` use `target().type()`.

The attributes `spine.signal.type` and `spine.entity.type` of `server-otel` become type names.

### 4. Behavior changes

- A query or a subscription whose target has a plain type name is served.
- A target with a string that has no slash and is not a known type, such as `nonsense`, is
  refused with `UNSUPPORTED_REQUEST` instead of `INVALID_REQUEST`: it is now read as
  the name of an unknown type. An empty string is still `INVALID_REQUEST`.
- **Upgrade order:** servers before clients. An earlier server rejects a target with a plain
  type name. Servers that share a storage or a transport are upgraded together, as
  PR #1808 already requires for the inbox.

### 5. Tests, written first

- `TargetMixin`: `type()`, `messageClass()`, and `messageDescriptor()` for the prefixes
  `p`, `type.spine.io`, and for a plain name; a value without a type name is rejected.
- `Query.targetType()` and `Subscription.targetTypes()`: the same type written in
  different forms is one type.
- `Targets`: the written value is the literal `spine.test.queries.TestEntity`.
- `Signal.messageId()`: the literal value of `type_name`.
- `server`: a stored or received `MessageId` with a type URL of an earlier prefix is
  still matched by state subscribers and the publisher to other contexts. The specs of
  PR #1808 that use `earlierUpdateOf()` already check this.
- `server`: a query and a subscription with a plain type name are served; a string that
  names no known type is refused with `UNSUPPORTED_REQUEST`.
- The other tests of `core` and `client` move from `TypeUrl` to `TypeName`. The tests of
  `server` and `server-otel` change only where they call the changed methods.

One more trap for the later slices: a test that looks for a type in recorded strings and
expects to find none passes with either form. `StateUpdatesOfEveryContextSpec.updateChannels`
keeps type URLs until `ChannelId.target_type` changes in slice 2.

### 6. Version, build, PR

- `2.0.0-SNAPSHOT.1010`: breaking, and free. The base branch has `.1000`, PR #1810 `.1001`.
- `./gradlew clean build dokkaGenerate` with Corretto 17 and an empty local Maven
  repository, then `pre-pr`. The reviewer is asked to check each added Java line for
  deprecated API.
- A search by method name for hidden uses of `TypeUrl` in the diff.
- The PR is stacked on PR #1810, not on PR #1808, because it now changes `.proto` files,
  and PR #1810 edits all of them. No auto-merge.

## Sibling repositories

`gcloud-jvm`, `jdbc-storage`, `delivery`, `core-jvm-compiler`, `validation`, and `testlib`
do not call the four methods or use the renamed fields on `origin/master`.

`spine-ts` has its own copies of the `.proto` files, and compares type URLs as whole strings.
A JVM server reads what it sends. `spine-ts` must learn to read type names before it reads
targets or message IDs written by the JVM.

## Later slices of `server`

Files that name `TypeUrl` now: 60 main, 44 test, 19 test fixtures. Each slice also covers
the hidden uses of its methods.

| # | Slice | Main files | What changes |
|---|-------|-----------|--------------|
| 2 | Types and channels: `type`, `transport`, `integration` | 8 | `EventEnvelope.typeUrl()`, `EventClass.from(TypeUrl)`, `CommandClass`, `channelIdFor()`, `MessageChannel.targetType()` |
| 3 | `stand` | 17 | `Stand.exposedTypes()`, `exposedAggregateTypes()`, the type and subscription registries, the update handlers |
| 4 | Services and `BoundedContext`: the root package without `Identity`, and `query` | 16 | `ServiceDelegate`, `TypeDictionary`, `AppQueryHandlers`, `commandTypes()`, the `Duplicate…Exception` classes |
| 5 | `entity`, `storage`, with `Identity` | 8 | `Repository.entityStateType()`, `StorageConverter`, `EntityLifecycle`, `Identity.ofEntity()` |
| 6 | `delivery` | 10 | `DeliveryStrategy`, `Inbox`, `CatchUpStorage.readByType()`; 15 test and 7 fixture files |
| 7 | The rest | 0 | The remaining tests and fixtures, `server-testlib`, a migration guide for all the slices |

Slice 2 is planned in `types-channels-type-name.md`. It adds two calls of `toTypeUrl()` to `stand`,
in `EventTap` and `SubscriptionRecord`, which slice 3 removes, and removes the one in
`ThirdPartyPublisher`.

Slice 3 is planned in `stand-type-name.md`. It adds two calls of `toTypeUrl()`, in
`QueryService.of()` and `SubscriptionService.of()`, where the types exposed by `Stand` go to
`TypeDictionary`. Slice 4 removes them.

Slice 4 is planned in `services-context-type-name.md`. It removes the last calls of `toTypeUrl()`,
and the function itself. It also moves `VisibilityGuard`, which names no `TypeUrl`, but obtained
a name through `Repository.entityStateType()`.

Slice 5 is planned in `entity-storage-type-name.md`. It leaves two expressions
`TypeUrl.of(<the class of the entity state>)` at the border with `delivery`: in
`Repository.initInbox()`, and in the constructor of `CatchUpStarter`. Slice 6 replaces both with
`Repository.entityStateType()`. The function `jobStatusesOf()` of `SeveralRepositoriesCatchUpIgTest`
has a third one, for the fixture `jobStatuses()`.

Some uses of `TypeUrl` do not name it, because they call the deprecated `MessageClass.typeUrl()` of
`base`: `AppBlackBox` (slice 7).

The remaining fields change with the slice that writes them: `ExternalEventType.type_url` and
`ChannelId.target_type` in slice 2, `CatchUpId.projection_type` in slice 6. The last one is a part
of a record key, but nothing creates the ID of an existing job again, so a catch-up in progress
during the upgrade goes on under its stored ID.

Slice 6 is planned in `delivery-type-name.md`. After it, no main code of `server` uses
`TypeUrl`. Slice 7 still has to handle:

- `Sample` in the test fixtures of `server`, which calls `TypeUrl.from(Descriptor)`;
- `AppBlackBox` in `server-testlib`, which calls `MessageClass.typeUrl()`;
- the migration guide. It must tell the authors of a `DeliveryStrategy` that `indexFor()` takes
  a `TypeName`, and that a strategy that uses the text of the type may choose another shard. It must
  also say that servers sharing the storages of the `Delivery` are upgraded together, because
  an earlier version cannot read a type name in `CatchUpId.projection_type`.

The migration guide of slice 7 must say that servers sharing a transport are upgraded together,
because `ChannelId.target_type` is compared as a whole. The description of the PR of slice 2 has
the details.

Error Prone fails the build if Java code passes a `TypeUrl` to `contains()`, `get()`, or `remove()`
of a collection of `TypeName`s. It does not cover two cases, so check them by hand: `equals()`,
and the matchers of Kotest, such as `names shouldNotContain typeUrl`, which then always passes.

A message that holds a type may itself be a key in memory, as `ExternalEventType` was in
`ObserveWantedEvents`. Such a key must become a `TypeName`. Otherwise an old and a new value
of the field are two different keys for one type.
