---
slug: truncate-entity-histories
branch: claude/kind-mahavira-f8595a
owner: claude
status: in-progress
started: 2026-12-17
---

## Goal

An application truncates the histories of its entities with one call on `Application`, for default
and custom repositories, and for every tenant. Resolves SpineEventEngine/core-jvm#1738.

## Context

Aggregate repositories always journal the emitted events. Process manager repositories do so after
`recordEventHistory()`, and any entity repository may record the state history. The framework never
trims these histories, and the storages are reached only through `protected` members of
a repository. An entity added with `add(Class)` has no repository class to add a method to.

## Plan

1. `Application` gets three functions:
   - `truncateEventHistory(olderThan)` truncates the journals of all the repositories that journal;
   - `truncateEventHistory(entityClass, olderThan)` truncates the journal of one class;
   - `truncateStateHistory(entityClass, olderThan)` truncates the recorded states of one class.
2. In a multi-tenant context, they run for each tenant of the tenant index. The index is not touched
   if only single-tenant contexts are affected.
3. The class forms truncate even if the recording is off now, since earlier records may remain.
   The form without a class skips such repositories, so that it creates no empty tables.
4. An unknown class gives `IllegalArgumentException`, a closed application `IllegalStateException`.
5. If one repository or tenant fails, the others still run. Then the first failure is thrown.
6. The logic lives in the internal class `HistoryTruncation`.
7. Specs, KDoc, and section 7 of `docs/migration/aggregates-without-event-sourcing.md`.
8. Version `2.0.0-SNAPSHOT.1081`. The change only adds API.

There is no state-history function for all the classes: one time for all of them could delete
the states that the "state at a time" queries need.

## Not here

- `jdbc-storage` and `gcloud-jvm` do not override `RecordStorage.deleteMatching()`. They read
  the matching records in full, and Datastore then deletes them one by one.
- Scheduling: the application decides when to truncate.
- Trimming of `EventStore`.
