---
slug: services-context-type-name
branch: claude/services-context-type-name-daaf30
owner: claude
status: in-progress
started: 2026-12-15
---

## Goal

The services and `BoundedContext`, that is, the package `io.spine.server` without `Identity`, and
`io.spine.server.query`, identify Protobuf types with `TypeName`, not with the deprecated `TypeUrl`.
This is slice 4 of `core-client-type-name.md`.

## Plan

### 1. API

The API meant for users does not change. Everything that takes or returns a type is
package-private or `internal`: `ServiceDelegate`, `TypeDictionary`, `BoundedContext.commandTypes()`,
`BoundedContextBuilder.commandTypes()`, `AppQueryHandler.queryType`, `AppQueryHandlers.find()`,
and the constructors of the `Duplicate…Exception` classes. Each is changed in place.

The `Duplicate…Exception` classes are public, but have no properties with the type. Their messages
already show the type name, so they stay the same.

The constructors of these classes and the getter of `AppQueryHandler.queryType` are `internal` in
Kotlin, but public in the bytecode. The description of the PR names them.

### 2. Reading the type of a packed message

`CommandService` and `AppQueryDelegate` read the type from `google.protobuf.Any.type_url`.

| Value | Before | `TypeName.ofEnclosed()` | `typeNameIn()` | Wanted |
|-------|--------|-------------------------|----------------|--------|
| empty, or `p/` | `INVALID_REQUEST` | the same | the same | `INVALID_REQUEST` |
| `p/` and an unknown name | `UNSUPPORTED_REQUEST` | the same | the same | `UNSUPPORTED_REQUEST` |
| an unknown name, no slash | `INVALID_REQUEST` | `INVALID_REQUEST` | `UNSUPPORTED_REQUEST` | `UNSUPPORTED_REQUEST` |
| a known name, no slash | `INVALID_REQUEST` | `INVALID_REQUEST` | `INTERNAL_ERROR` for a served command | `UNSUPPORTED_REQUEST` |

PR #1812 made the third row `UNSUPPORTED_REQUEST` for the targets of queries and topics. The last
row differs from a target, where a plain name is valid: the type URL of a packed message must
have a slash, and `AnyPacker` does not unpack a message without it. With `typeNameIn()` alone,
the command would get to its context, and fail there as if the server were at fault.

The last two rows have one answer on purpose. `CommandService` refuses internal and unknown types
alike. If the answers differed, a client could send plain names to find out which internal types
the server has.

So neither function fits alone. `Any.requestedTypeName()`, `internal` in `PackedMessages.kt`,
throws `UnknownTypeException` if there is no slash, and calls `TypeName.ofEnclosed()` otherwise.

`AppQueryExecutor` gets a query whose type is already checked, so it calls `TypeName.ofEnclosed()`.

### 3. State types

`ContextRegistry` and `VisibilityGuard` obtain the name from the class of the entity state, as
`InMemoryTypeRegistry` does since slice 3. They do not call `Repository.entityStateType()`, which
returns a `TypeUrl` until slice 5. Moving that method now is not smaller: it would change
`EntityClass`, `StorageConverter`, `EntityLifecycle`, `StorageSpec`, and `Inbox` too.

### 4. Lookups checked by hand

| Lookup | Argument comes from |
|--------|---------------------|
| `TypeDictionary`: `map.get()` | `ServiceDelegate.find()` and `findContextOf()`, through a typed parameter |
| `AppQueryHandlers`: `byType[]` | `AppQueryExecutor`, through a typed parameter |
| `ContextRegistry`: `serving` and `handling`, `putIfAbsent()` | typed maps |
| `VisibilityGuard`: `repositories` | typed map |

### 5. `toTypeUrl()`

Its last five calls go away, so the function and `TypeNameExts.kt` are removed in this slice.

### 6. Tests, written first

- `TargetTypeFormsSpec`: adds the prefix `type.googleapis.com` for queries and topics.
- `PackedTypeFormsSpec`: a command and an Application Query are served with the prefixes
  `p`, `type.spine.io`, and `type.googleapis.com`.
- `CommandServiceErrorCaseSpec`, `QueryServiceAppQueryErrorCaseSpec`: the rows of the table above.
- The specs of duplicates already check the rejection, the whole message, and that distinct types
  are allowed.
- The other tests of the package move to `TypeName`.

### 7. Version, build, PR

- `2.0.0-SNAPSHOT.1040`: the base branch has `.1030`.
- `./gradlew clean build dokkaGenerate` with Corretto 17 and an empty local Maven repository,
  then `pre-pr`.
- The PR is stacked on PR #1816. No auto-merge.

## Sibling repositories

`gcloud-jvm`, `jdbc-storage`, `delivery`, `core-jvm-compiler`, `validation`, and `testlib` do not
use the changed declarations on `origin/master`.
