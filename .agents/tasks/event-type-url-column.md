---
slug: event-type-url-column
branch: claude/intelligent-khorana-d2474d
owner: claude
status: in-progress
started: 2026-12-14
---

## Goal

Move core-jvm to `base` `2.0.0-SNAPSHOT.475`, which identifies a Protobuf type by its
full name only, and align the event store and catch-up with it.

## Context

- `base` `.475` is base-libraries PR #981 (not merged; in Maven Local only). `TypeSet` and
  `KnownTypes` throw `IllegalStateException` when two types from different `.proto` paths
  share a name. `AnyPacker` packs as `p/<full.name>` and ignores the prefix when it
  unpacks. `TypeUrl` and `(type_url_prefix)` are deprecated. Notes from the `base`
  session: `base-type-name-identity.md`.
- The earlier plan (store full type URLs in `EventColumn.type`) is dropped. Type names
  are unique by construction now, so a name column is unambiguous; old records already
  hold names, so nothing migrates.
- CI cannot resolve `.475` until PR #981 is merged and published, so this branch stays
  local (or draft) until then.

## Plan

### PR 1 (this branch): switch and event types — implemented, uncommitted

Build green on `.475` (`build dokkaGenerate`). Two tests compared whole type URL strings
with `type.spine.io/` (`QueryTest`, `ViolationsWatch`); fixed. `MatchFilter` now matches
nothing for an unknown type name instead of throwing `UnknownTypeException`.

1. `buildSrc/.../local/Base.kt`: `version` and `versionForBuildScript` → `.475`
   (a `config` file; no `./config/pull`). Bump `version.gradle.kts`.
2. `EventColumn.type`: keep type names; fill via `TypeName.ofEnclosed(…)`.
   `EventFilter.event_type` stays a type name.
3. `MatchFilter`: compare `TypeName.ofEnclosed(event.getMessage())` with the filter's
   name; drop the `TypeName.toUrl()` round trip through `KnownTypes`.
4. `CatchUp.Request.event_type`: the proto doc says "type names", matching what
   `CatchUpStarter` sends.
5. Tests: filtering by name in `DefaultEventStoreTest`/`QueriesTest`.
6. `./gradlew build`; fix what `.475` breaks: a name clash among core-jvm protos is
   fixed by renaming, never by working around the check; tests that expect
   `type.spine.io/` compare names instead.

### PR 2: drop `(type_url_prefix)`

Remove the option from 312 `.proto` files; drop `import "spine/options.proto";` where
the file uses no other Spine option. Mechanical, but it touches every proto file, so a
separate PR keeps PR 1 reviewable.

### PR 3+: off the `TypeUrl` API

464 references in 153 files (105 Java, 48 Kotlin). Slice by module.

### Owner's decision: the `string type_url` proto fields

These hold URL strings, and `base` no longer parses them:
- persisted: `InboxId.type_url` (inbox storage IDs);
- client-facing: `Target.type` in `client/filters.proto` (written by `spine-ts`);
- System events and records: `command_log`, `command_log_events`, `query_events`,
  `subscription_events`, `diagnostic_events`, `core/diagnostics.proto`;
- `broker.proto` (integration messages between contexts).

Turning them into type names changes stored data and the client protocol, so each
needs the owner's call (rename to `type_name`, or keep the field and accept both forms).
