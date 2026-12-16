---
slug: entity-storage-type-name
branch: claude/entity-storage-type-name-6a9fb4
owner: claude
status: in-progress
started: 2026-12-15
---

## Goal

The packages `entity` and `storage` of `server` identify Protobuf types with `TypeName`, not
with the deprecated `TypeUrl`. This is slice 5 of `core-client-type-name.md`.

## Plan

### 1. API changes

Each method is replaced. No deprecated twin stays.

| Before | After |
|--------|-------|
| `Repository.entityStateType(): TypeUrl` | `Repository.entityStateType(): TypeName` |
| `EntityClass.stateTypeUrl(): TypeUrl` | removed; use `EntityClass.stateType().name()` |
| `StorageConverter(TypeUrl, EntityFactory)`, protected | `StorageConverter(TypeName, EntityFactory)` |
| `StorageConverter.entityStateType(): TypeUrl`, protected | `StorageConverter.entityStateType(): TypeName` |
| `StorageSpec.of(BoundedContextName, TypeUrl, Class)` | `StorageSpec.of(BoundedContextName, TypeName, Class)` |
| `StorageSpec.entityStateUrl(): TypeUrl` | `StorageSpec.entityStateType(): TypeName` |
| `EntityLifecycle(Object, TypeUrl, …)`, protected, `@Internal` | `EntityLifecycle(Object, TypeName, …)` |
| `Identity.ofEntity(Object, TypeUrl)`, `@Internal` | `Identity.ofEntity(Object, TypeName)` |

**`EntityClass`.** It already has `stateType(): MessageType`, and `MessageType.name()` is the
wanted name, so there is no new method. `stateType()` created a `MessageType`, with the
declarations of all the fields, on each call, and nothing called it. Now `EntityLifecycle` needs
the type on each dispatch, so the class keeps the `MessageType` in the field that held the
`TypeUrl`.

**`Identity.ofEntity()`** was planned for slice 6. Its only caller is `EntityLifecycle`, so
moving it now avoids a conversion, and takes nothing from `delivery`.

### 2. The border with `delivery`

`Delivery.newInbox()` and `CatchUpStarter` keep `TypeUrl` until slice 6.
`Repository.initInbox()` and the constructor of `CatchUpStarter` obtain it from the class of
the entity state, with `TypeUrl.of()`.

The other way is to move the parameter of `newInbox()` now. It is not smaller:

- The type goes from `newInbox()` through `Inbox` and `InboxPart` to
  `DeliveryStrategy.indexFor()`, which users implement. So either all of them move, which is
  most of slice 6, or a conversion stays somewhere on the way.
- That conversion would start from a name, not from a class. `TypeName.toUrl()` of `base` is
  deprecated, and throws for a type unknown to the server.
- `CatchUpStarter` writes the URL to `CatchUpId.projection_type`, a part of a record key. This
  stored value changes in slice 6.

Slice 6 replaces both expressions with `entityStateType()`.

### 3. Equality, keys, and serialization

- `StorageConverter` is not `Serializable`. The type takes part in its `equals()` and
  `hashCode()`. `TypeUrl` already compares only names, so the result is the same.
- `EntityClass` compares the types in `equals()` too. `MessageType` compares full names.
- Nothing uses `StorageSpec` as a key: the framework does not use the class, and it is
  deprecated. It stays, because a stale repository uses it (see
  `remove-unused-production-code.md`). It is `Serializable`, and its field is renamed, and has
  another type. An instance serialized earlier would be read with `null` instead of the type, so
  `serialVersionUID` changes, and reading fails at once.
- No message, column, or storage key changes. `MessageId.type_name` of an entity already holds a
  name.

### 4. Workarounds of the earlier slices

`InMemoryTypeRegistry`, `ContextRegistry`, and `VisibilityGuard` call
`Repository.entityStateType()` again, instead of obtaining the name from the state class.

### 5. Texts

Two messages show the type name without the prefix `p/`, because they print `entityStateType()`:
the one of `ProjectionRepository.catchUp()` for an empty set of IDs, and the warning of
`RecordBasedRepository` on a failed deletion.

### 6. Tests

- `EntityStateTypeSpec`, new: `EntityClass`, `Repository`, `StorageConverter` of a repository,
  and the events posted by `EntityLifecycle` give the literal name of the type.
- `DefaultConverterSpec`: converters that differ only in the type are not equal.
- `StorageSpecTest`: specs that differ only in the context are not equal.
- `SeveralRepositoriesCatchUpIgTest`: the statuses of both the caught-up and the other
  repositories are read through one function, so the check for no jobs has a counterpart that
  finds them.
- The other tests that call the changed methods move to `TypeName`.

### 7. Version, build, PR

- `2.0.0-SNAPSHOT.1050`: breaking; the base branch has `.1040`.
- `./gradlew clean build dokkaGenerate` with Corretto 17 and an empty local Maven repository,
  then `pre-pr`.
- The PR is stacked on the branch of slice 4. No auto-merge.

## Sibling repositories

`gcloud-jvm`, `jdbc-storage`, `delivery`, `core-jvm-compiler`, `validation`, and `testlib` do
not use the changed methods on `origin/master`.
