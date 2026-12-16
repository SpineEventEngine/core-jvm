---
slug: require-delivery-work-registry
branch: claude/upbeat-jepsen-12a576
owner: claude
status: in-progress
started: 2026-12-16
---

## Goal

A `Delivery` never gets an in-memory `ShardedWorkRegistry` silently. `DeliveryBuilder.build()`
fails if no registry is set.

## Context

The registry is the lock that lets only one node deliver a shard at a time. `build()` creates
an `InMemoryShardedWorkRegistry` if none is set, and it locks only its own process. If several nodes
share an `InboxStorage`, two of them may deliver one shard at once. Signals are then handled twice,
and changes of entities are lost, with no error.

The change is stacked on SpineEventEngine/core-jvm#1821, which does the same for the storages.

## Plan

1. `DeliveryBuilder.build()` throws `IllegalStateException` that names `setWorkRegistry()`, before
   it creates any storage.
2. `Delivery.local()`, `localAsync()`, and `direct()` set the in-memory registry themselves.
3. `ServerEnvironment.delivery()` still returns `Delivery.local()` if no `Delivery` is configured.
   Outside of `Tests`, it logs a warning that this `Delivery` suits only one node. It does not fail:
   the framework cannot tell one node from several, and a failure would break every application
   on one node that relies on the default.
4. Update the callers in the tests and the test fixtures, the specs, and the docs.
5. Migration guide `docs/migration/delivery-work-registry.md`.
6. Version `2.0.0-SNAPSHOT.1080`, a breaking change.
7. `./gradlew clean build dokkaGenerate`.

## Not here

- `JdbcShardedWorkRegistry.pickUp()` in `jdbc-storage` reads, writes, and reads again with no
  transaction. Two nodes seem to be able to pick up one shard if their steps interleave.
- A `StorageFactory` that creates the registry, so that the lock always matches the storage.
  It needs a way to release the sessions of crashed nodes.
