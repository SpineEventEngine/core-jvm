---
slug: framework-records
branch: claude/framework-records-271b03
owner: claude
status: in-progress
started: 2026-12-21
---

## Goal

core-jvm tells storage libraries which records the framework stores for its own needs.
`FrameworkRecords` in `io.spine.server.storage` is the one list. gcloud-jvm and jdbc-storage
call it to lock the column mapping of these records, instead of keeping their own copies.

## Context

Since Base `5973d35`, `Time.currentTime()` fills all nine nanosecond digits of a `Timestamp`.
The framework reads its own records page by page by time and compares the stored times exactly,
so the storages keep the `Timestamp` columns of these records as integer nanoseconds and let
no application mapping change them. gcloud-jvm#215 and jdbc-storage#189 each added a local list,
and the copies drifted: one missed the shard sessions, and they disagreed on `Tenant`.

Decided by the owner (2026-12-21): `Tenant` is not a framework record; no migration concern;
the class is `@SPI`.

## Plan

1. `FrameworkRecords` (Kotlin `object`, `@SPI`) with `@JvmStatic includes(RecordSpec)` and
   `isFrameworkType(Class)`. Source types: `Event`, `InboxMessage`, `CatchUp`,
   `ShardSessionRecord`; the state history by its `EntityStateKey` identifiers.
2. Fix the docs of `RecordSpec` and of the journal spec in `EntityEventStorage.kt`: the source
   type of the journal is `Event`, not the entity state, since July 2026.
3. Guard spec: a recording `StorageFactory` creates each framework storage of core and checks
   every captured spec. `Tenant` and an application spec are not included.
4. Version `2.0.0-SNAPSHOT.1082`.
5. `./gradlew build dokkaGenerate`, then `pre-pr`.

## Not here

- gcloud-jvm and jdbc-storage switch to this class in follow-up PRs once it is published.
- Core keeps no storage of shard sessions: each storage library builds that spec itself.
