---
slug: event-type-url-column
branch: claude/intelligent-khorana-d2474d
owner: claude
status: in-progress
started: 2026-12-14
---

## Goal

Move core-jvm to `base` `2.0.0-SNAPSHOT.476`, which identifies a Protobuf type by its
full name only, and align the event store and catch-up with it.

## Context

- `base` `.475` is base-libraries PR #981 (merged 2026-12-15). `TypeSet` and
  `KnownTypes` throw `IllegalStateException` when two types from different `.proto` paths
  share a name. `AnyPacker` packs as `p/<full.name>` and ignores the prefix when it
  unpacks. `TypeUrl` and `(type_url_prefix)` are deprecated. Notes from the `base`
  session: `base-type-name-identity.md`.
- The earlier plan (store full type URLs in `EventColumn.type`) is dropped. Type names
  are unique by construction now, so a name column is unambiguous; old records already
  hold names, so nothing migrates.

## Plan

### PR 1 (this branch): switch and event types — implemented

Two tests compared whole type URL strings with `type.spine.io/` (`QueryTest`,
`ViolationsWatch`); fixed. `MatchFilter` now matches nothing for an unknown type name
instead of throwing `UnknownTypeException`, and trims the name as `Queries` does.

1. `buildSrc/.../local/Base.kt`: `version` and `versionForBuildScript` → `.475`
   (a `config` file; no `./config/pull`). Bump `version.gradle.kts`.
2. `EventColumn.type`: keep type names; fill via `TypeName.ofEnclosed(…)`.
   `EventFilter.event_type` stays a type name.
3. `MatchFilter`: compare `TypeName.ofEnclosed(event.getMessage())` with the filter's
   name; drop the `TypeName.toUrl()` round trip through `KnownTypes`.
4. `CatchUp.Request.event_type`: the proto doc says "type names", matching what
   `CatchUpStarter` sends.
5. Tests: filtering by name in `DefaultEventStoreTest` and `MatchFilterTest`.
6. `./gradlew build`; fix what `.475` breaks: a name clash among core-jvm protos is
   fixed by renaming, never by working around the check; tests that expect
   `type.spine.io/` compare names instead.
7. Comparisons of type URL strings and of packed IDs ignore the prefix, so that data
   with the earlier `type.spine.io/` prefix still matches: subscriptions from existing
   clients (target type and ID filter), `MessageId.isEvent()`/`isCommand()`, updates of
   entity states from other contexts, matching messages to catch-up jobs, deduplication
   of inbox messages, and `EventFilter.aggregate_id`.
   `PackedMessages.withStandardPrefix()` converts packed IDs before they are compared
   or used as keys.
8. The columns the storages query by hold no type URLs:
   - `entity_id` of `EntityEventColumns` and `EntityStateHistoryColumns` is the compact
     JSON of the ID, not a packed `Any`. The ID type is not needed, because a history
     storage serves one entity class. `Identifier.toString()` is unsuitable: for
     a message ID with one field set it returns only the value, so IDs may collide.
   - `EntityStateKey`, the record key of the state history, also held this JSON, in the field
     `entity`. PR #1812 restored the packed `entity_id`, because the JSON lost the type of
     the ID. The storage converts the ID with `withStandardPrefix()`, so writing the same
     version again still overwrites the record.
   - `CatchUp.projection_type` is a type name. `CatchUpId.projection_type` stays a URL.
9. `InboxId.type_url` is renamed to `type_name` and holds a type name. The field number
   stays, so messages stored earlier can be read: `typeNameIn()` takes the name from
   both forms. An earlier version cannot read a plain name, so the servers that share
   an inbox storage are to be upgraded together.

Not covered:

- Records written by earlier 2.0 snapshots keep the old column values. Entity history
  written before the upgrade is not found, and a catch-up in progress during the upgrade
  does not prevent starting another one. Writing an entity version stored before
  the upgrade again adds a second record of the state. `truncate()` of a JDBC or Datastore
  storage does not delete the states stored earlier, because the storage computes the keys
  from the records, and the computed key has another prefix than the stored one. `trim()`
  skips the states stored by `.1000`–`.1002` for the same reason: their keys have the field
  `entity`. So their table or kind is to be dropped by hand. No release has these columns,
  so there is no migration.
- `InboxColumn.inbox_id` holds the type URL of the packed entity ID, but nothing queries
  by it.
- `spine-ts` has its own copy of `InboxId` with `type_url`, and compares its value as
  a whole string in the server and in the delivery client. It is to be adapted before it
  shares an inbox storage with the JVM.
- `jdbc-storage` and `delivery` call `InboxId.Builder.setTypeUrl()` in their tests and
  fixtures, so they need an update when they move to this version.
- `ChannelId` and `ExternalEventType` hold URL strings, so contexts running different
  versions do not find each other's channels. Left for the `TypeUrl` PR.

### PR 2: drop `(type_url_prefix)` — implemented

Branch `claude/drop-type-url-prefix-c80fa2`, stacked on PR 1. A separate PR keeps PR 1
reviewable: the change is mechanical, but it touches every proto file.

- The option is removed from all 312 `.proto` files, and `import "spine/options.proto";`
  from the 129 files that used nothing else declared there.
- The Spine Compiler still reads the option, and takes `type.googleapis.com` without it.
  It uses the prefix only in the keys by which it finds types, and builds both the keys
  and the names it looks up from the descriptors, so the generated code does not depend
  on the value. Generated sources of all modules before and after differ only in
  the embedded descriptors, the registration of the option, and the line numbers of
  `.proto` files in comments.
- The Gradle build does not show the `protoc` warnings about unused imports. To see them,
  run `protoc` directly.

### PR 3+: off the `TypeUrl` API

464 references in 153 files (105 Java, 48 Kotlin). Slice by module.

### Owner's decision: the `string type_url` proto fields

These hold URL strings, and `base` no longer parses them:
- persisted: `CatchUpId.projection_type`, a part of the record key of a catch-up job;
- client-facing: `Target.type` in `client/filters.proto` (written by `spine-ts`);
- System events and records: `command_log`, `command_log_events`, `query_events`,
  `subscription_events`, `diagnostic_events`, `core/diagnostics.proto`;
- `broker.proto` (integration messages between contexts).

Turning them into type names changes stored data and the client protocol, so each
needs the owner's call (rename to `type_name`, or keep the field and accept both forms).
`InboxId.type_url` was on this list, and is now renamed in PR 1.
