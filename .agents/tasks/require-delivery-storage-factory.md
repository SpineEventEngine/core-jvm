---
slug: require-delivery-storage-factory
branch: claude/require-delivery-storage-factory-a880ca
owner: claude
status: in-progress
started: 2026-12-16
---

## Goal

A `Delivery` never gets in-memory storages silently. `Delivery.newBuilder()` takes only
the `NodeId`, and `DeliveryBuilder` has a setter for the `StorageFactory`.

## Context

`Delivery.newBuilder(NodeId, @Nullable StorageFactory)` took `null` and created the storages in
memory. In-memory storages suit only tests, and it is easy to forget to replace them. With several
nodes, a node that does not know of a catch-up job could deliver live events to a projection in
the middle of its catch-up. The need came from SpineEventEngine/delivery#89, where the inboxes live
on the Delivery Server, and the application must supply the `CatchUpStorage`.

## Plan

1. `DeliveryBuilder`: the constructor takes the `NodeId`; add `setStorageFactory()`,
   `getStorageFactory()`, and `hasStorageFactory()`. `build()` throws `IllegalStateException` if
   a storage is not set, and there is no factory to create it. An application that sets both
   storages needs no factory.
2. `Delivery.local()`, `localAsync()`, `direct()`, and the two test helpers no longer take `null`.
   Otherwise, they would need an in-memory fallback of their own.
3. `ServerEnvironment.delivery()` uses `storageFactory()`, which throws outside of `Tests` if no
   factory is configured. Remove `optionalStorageFactory()`, which loses its only caller.
4. Update the callers in the tests and the test fixtures, the specs, and the docs.
5. Migration guide `docs/migration/delivery-storage-factory.md`.
6. Version `2.0.0-SNAPSHOT.1070`, a breaking change.
7. `./gradlew clean build dokkaGenerate`.

## Not here

- `DeliveryBuilder.build()` also falls back silently to `InMemoryShardedWorkRegistry`. With several
  nodes, it lets two of them pick up one shard at the same time.
- `useDelivery()` does not pass the `ServerEnvironment` to its function.
