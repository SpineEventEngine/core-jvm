---
slug: stand-type-name
branch: claude/stand-type-name-9f8a8b
owner: claude
status: in-progress
started: 2026-12-15
---

## Goal

The package `io.spine.server.stand` identifies Protobuf types with `TypeName`, not with
the deprecated `TypeUrl`. This is slice 3 of `core-client-type-name.md`.

## Plan

### 1. API changes

| Before | After |
|--------|-------|
| `Stand.exposedTypes(): ImmutableSet<TypeUrl>` | `Stand.exposedTypes(): ImmutableSet<TypeName>` |
| `Stand.exposedAggregateTypes(): ImmutableSet<TypeUrl>` | `Stand.exposedAggregateTypes(): ImmutableSet<TypeName>` |

The methods keep their names, because the names do not mention a URL. No `.proto` file and
no stored data change.

### 2. Package-private code

- `TypeRegistry`, `SubscriptionRegistry`, `SubscriptionRecord`, and the update handlers take
  and return `TypeName`. All calls of `toTypeUrl()` in the package go away.
- `EventUpdateHandler.expectedType` goes away: `UpdateHandler.eventType()` now returns
  the same name.
- `InMemoryTypeRegistry` obtains the name from the class of the entity state. It does not call
  `Repository.entityStateType()`, which returns a `TypeUrl` until slice 5.

### 3. Lookups

The registries are maps and sets, so `javac` accepts a lookup with a `TypeUrl`, which finds nothing.
Error Prone rejects it with `CollectionIncompatibleType`, so production code cannot have such
a lookup. The table lists what was checked by hand.

| Lookup | Argument comes from |
|--------|---------------------|
| `AbstractTargetValidator`: `allTypes().contains()` | `Target.type()` |
| `InMemoryTypeRegistry`: `repositories.get()` | `Query.targetType()`, through a typed parameter |
| `TenantSubscriptionRegistry`: `typeToRecord.get()`, `containsKey()` | `EventEnvelope.messageTypeName()`, through a typed parameter |
| `TenantSubscriptionRegistry`: `typeToRecord.remove()` | `SubscriptionRecord.eventTypes()` |
| `SubscriptionRecord`: `handlers.get()` | `EventEnvelope.messageTypeName()` |

No message that holds a type is a key here. The other keys are `SubscriptionId`, `TenantId`, and
packed entity IDs. The packed IDs are compared after `withStandardPrefix()`.

### 4. Callers

`QueryService` and `SubscriptionService` pass `exposedTypes()` to `TypeDictionary`. Each converts
the names with `toTypeUrl()`. Moving `TypeDictionary` now would need more conversions: in
`ServiceDelegate`, which looks types up by `TypeUrl`, and in `CommandService`, which fills
the dictionary from `BoundedContext.commandTypes()`. Slice 4 moves all of them together.

### 5. Tests, written first

- `StandTypeFormsSpec`: a subscription gets an event whatever form its target type, or the type
  URL of the event, has; and an entity update whatever form the type of the entity has.
  It also checks that a cancelled subscription gets nothing.
- The checks for an absent type get a `TypeName`, and a check that the same value is found
  when it must be: `BoundedContextSpec`, `SubscriptionRecordMultiTargetSpec`.
- The other tests and fixtures of the package move to `TypeName`.

### 6. Version, build, PR

- `2.0.0-SNAPSHOT.1030`: breaking; the base branch has `.1020`.
- `./gradlew clean build dokkaGenerate` with Corretto 17 and an empty local Maven repository,
  then `pre-pr`.
- The PR is stacked on PR #1814. No auto-merge.

## Sibling repositories

`gcloud-jvm`, `jdbc-storage`, `delivery`, `core-jvm-compiler`, `validation`, and `testlib` do not
use the changed methods on `origin/master`.
