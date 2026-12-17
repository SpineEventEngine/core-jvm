# Migrating aggregates off event sourcing

This guide walks you through upgrading application code to the non-event-sourced
`Aggregate`. It is the practical companion to
[ADR 0001 — Aggregates without event sourcing](../adr/0001-aggregates-without-event-sourcing.md),
which records the design decisions (referenced below as **D1**–**D10**).

## What changed, in one paragraph

An aggregate no longer reconstructs its state by replaying events. It loads from its
**latest persisted state** (an `EntityRecord`) and mutates that state **inside the command
handler or event reactor** that emits the events. Events remain first-class — versioned,
stored in an append-only journal, and posted to the `EventBus` — but they are traceability
records, never replayed into state. Event appliers are gone with the `@Apply` annotation:
a class that still declares one does not compile.

## At a glance

| Area | Before (event-sourced) | After (this release) |
|------|------------------------|----------------------|
| State change | `@Apply` applier mutates state from a played event | `@Assign` / `@React` mutates `builder()` in-body |
| Loading | replay the journal (± a snapshot) | read the latest `EntityRecord` |
| `@Apply` | required for every state transition | **removed** — a leftover applier is a compile error |
| Version | advanced per emitted event (`v+1..v+N`) | **+1 per command**, like a `ProcessManager` |
| Event import | `@Apply(allowImport = true)` + `ImportBus` | **removed** — use reactions to the events of other contexts / gateways |
| Dedup | always-on aggregate `DoubleDispatchGuard` | guard **opt-in, off** (performance); delivery has its own time-window dedup |
| Recent history | `historyBackward()` (window = last snapshot) | `eventHistoryBackward(depth)` — explicit window |
| Snapshots | `setSnapshotTrigger()`, `toSnapshot()` | **removed** — use `setEventHistoryDepth()` |

## 1. Move applier bodies into handlers

This is the core migration. For every `@Apply` method, move its body into the `@Assign`
command handler or `@React` reactor that emits the corresponding event, mutating state
through `builder()`. Then delete the `@Apply` method.

**Before** — the handler returns the event; a separate applier mutates state:

```kotlin
@Assign
fun handle(c: AddItem): ItemAdded =
    itemAdded { item = c.item }

@Apply
private fun on(e: ItemAdded) {
    builder().addItem(e.item)   // state change lived here
}
```

```java
@Assign
ItemAdded handle(AddItem c) {
    return ItemAdded.newBuilder()
                    .setItem(c.getItem())
                    .build();
}

@Apply
private void on(ItemAdded e) {
    builder().addItem(e.getItem());   // state change lived here
}
```

**After** — the handler mutates state and returns the event. In Kotlin, prefer the builder
DSL inherited from `TransactionalEntity` over calling `builder()` directly — `alter { }`
applies changes, while `update { }` applies and returns the builder:

```kotlin
@Assign
fun handle(c: AddItem): ItemAdded {
    alter { addItem(c.item) }   // moved into the handler
    return itemAdded { item = c.item }
}
```

```java
@Assign
ItemAdded handle(AddItem c) {
    builder().addItem(c.getItem());   // moved into the handler
    return ItemAdded.newBuilder()
                    .setItem(c.getItem())
                    .build();
}
```

### Lifecycle flags move too

If an applier flipped a lifecycle flag with `setArchived(true)` / `setDeleted(true)`, that
call moves into the command handler or reactor body (D4). Both `@Assign` and `@React` may
set lifecycle flags directly:

```kotlin
@Assign
fun handle(c: ArchiveProject): ProjectArchived {
    setArchived(true)   // was in the @Apply applier
    return projectArchived { project = id() }
}
```

```java
@Assign
ProjectArchived handle(ArchiveProject c) {
    setArchived(true);   // was in the @Apply applier
    return ProjectArchived.newBuilder()
                          .setProject(id())
                          .build();
}
```

A reactor that only flips a flag emits nothing (`return noReaction()`); if it must also notify
other aggregates, emit a *distinct* event rather than re-emitting the one it reacted to (which
would route straight back into the same reactor).

### What the framework does for you

The framework opens an `AggregateTransaction` **before** invoking the receptor (exactly as
for a `ProcessManager`), validates the built state **once** when the receptor returns, and
commits. A handler exception, a rejection, or an invalid built state rolls the whole
dispatch back — nothing is stored, nothing is posted. Because all mutations of a dispatch
accumulate in one builder and are validated atomically, an aggregate can no longer be left
"partially valid" (the historical event-sourcing hazard this release removes).

### Emission rules (unchanged in spirit, D4)

- `@Assign` **must emit at least one event, or reject.** Updating state is optional.
- `@React` **may emit zero events** (`NoReaction`). It may update state, set lifecycle
  flags, both, or neither.

A zero-event reactor that only changes business state **is** persisted — the store gate was
widened to fire on a state change, not only on emitted events or lifecycle changes.

### `@Apply` is removed

As of `2.0.0-SNAPSHOT.760`, the `@Apply` annotation no longer exists, so an aggregate that
still declares an applier fails to compile: `io.spine.server.aggregate.Apply` cannot be
resolved. Move the body of each such method as shown above, and delete the method.

Earlier 2.0 snapshots kept the annotation as deprecated, and rejected such a class with a
`ModelError` when the context was built.

## 2. Preventive validation (optional): `tryAlter` and `validate()`

When a state transition might violate a declared constraint, guard it **before** the change
touches the live builder, instead of relying on the commit-time rollback (D9). `tryAlter { }`
runs the mutation on a scratch copy of the builder, validates the candidate, and merges it
only when clean — otherwise it leaves the live state untouched and returns the constraint
violations. It is available on any `TransactionalEntity`, so process managers get it too.

A command handler turns violations into a **rejection**:

```kotlin
@Assign
@Throws(OutOfStock::class)
fun handle(cmd: ReserveItems): ItemsReserved {
    val violations = tryAlter { inStock = state.inStock - cmd.quantity }
    if (violations.isNotEmpty()) {            // would go negative
        throw OutOfStock.newBuilder()
            .setStock(id())
            .setRequested(cmd.quantity)
            .build()
    }
    return itemsReserved { stock = id(); quantity = cmd.quantity }
}
```

A reactor **skips the update** — an event is a fact and cannot be rejected. Returning
`NoReaction` speaks only about emission; the state stays untouched because `tryAlter`
withheld the change:

```kotlin
@React
fun on(event: BulkOrderPlaced): EitherOf2<ItemsReserved, NoReaction> {
    val violations = tryAlter { inStock = state.inStock - event.quantity }
    return if (violations.isEmpty())
        EitherOf2.withA(itemsReserved { stock = id(); quantity = event.quantity })
    else
        EitherOf2.withB(noReaction())         // no events; the change was withheld
}
```

> ⚠️ The `block` of `tryAlter` operates on the scratch builder (its receiver). Do not nest
> `alter { }` / `update { }` inside it — those mutate the **live** builder and defeat
> the guard.

Its in-place companion, `builder().validate()`, probes the builder's *current* content
(including content that is already invalid) and returns the violations without building. A
command handler about to reject can mutate live and probe, since the rejection rolls the
transaction back anyway:

```kotlin
alter { inStock = state.inStock - cmd.quantity }
val violations = builder().validate()
if (violations.isNotEmpty()) { /* throw the rejection */ }
```

Prefer `tryAlter` in a reactor (there is no way to un-mutate the live builder); prefer
`validate()` when you are going to reject anyway.

## 3. Event import is removed

Event import is gone with event sourcing (D1, revised). Its replay-era purpose —
rebuilding state from imported events — no longer exists. Removed from the runtime:

- `@Apply(allowImport = true)`,
- `ImportBus`, `EventImportEndpoint`, `EventImportDispatcher`,
  `UnsupportedImportEventException`,
- `AggregateRepository.setupImportRouting` / `eventImportRouting`,
- `AggregateClass.importableEvents()` / `importsEvents()`,
- the testing API `BlackBox.importsEvent`.

Route external facts through standard idioms instead:

| Old use of import | Replacement |
|-------------------|-------------|
| Facts from another Bounded Context | a `@React` reactor for the event; a reactor takes the events of every Bounded Context |
| Facts from a third-party / legacy system | a gateway (adapter, process manager, or command) that converts them into this context's commands or events |
| Bulk seeding / data migration | storage-level state writes (the record is the source of truth) |
| Test arrangement | real commands and events through `BlackBox` |

As of `2.0.0-SNAPSHOT.880`, the `InboxLabel.IMPORT_EVENT` label and the `EventImported`
system event are removed as well. Earlier 2.0 snapshots kept them for wire compatibility,
though nothing produced either one.

## 4. Version advances +1 per command, not per event

An aggregate's version now advances **by one per command (or reaction) dispatch**,
regardless of how many events the handler emits — the same rule a `ProcessManager` already
uses (D3). Every event of one dispatch carries the aggregate's **pre-dispatch** version.
A dispatch that changes only the lifecycle flags — e.g. a reaction archiving the
aggregate without emitting events — advances the version too: the persisted record
changes, and consumers keyed by the version (such as the entity state history) must
never observe two distinct records under one version. Only a dispatch that changes
nothing at all leaves the version as is.

**Observable change.** Previously, the events of one command bore distinct versions
`v+1..v+N` and the aggregate ended at `v+N`. Now those events share one version and the
aggregate ends at `v+1`. If any consumer relied on distinct per-event aggregate versions,
revisit it.

**Ordering is unaffected under the default time source.** Same-command events are ordered by
their per-event timestamps, which the framework stamps at microsecond spacing in emission
order; the version is only a tiebreaker and is effectively never reached. Ordering can fall
back to event-id order only under a custom coarse `Time.Provider` that hands out identical
timestamps, or a dispatch emitting more than 1000 events in a single millisecond — both
deterministic across reads, just not necessarily emission order.

## 5. Deduplication and the double-dispatch guard

Two independent deduplication mechanisms exist, and they are not interchangeable:

- The **delivery layer** deduplicates within a short *time* window, keyed on the incoming
  signal and the target entity (so one event fanned out to many aggregates is not falsely
  deduplicated — D5). Size its `deduplicationWindow` in production to your realistic
  redelivery/retry horizon.
- The aggregate-level **`DoubleDispatchGuard`** deduplicates against the last
  `eventHistoryDepth()` *signals* (default 100), however long ago they were dispatched —
  a count-based window, not a time-based one.

The guard is **opt-in, per repository, and off by default**, and the reason is performance:
enabling it adds a bounded journal read to every dispatch. It is *not* off because the delivery
layer makes it redundant — the two cover different windows (time vs. signal count).

```kotlin
class OrdersRepository : AggregateRepository<OrderId, Order, OrderState>() {
    init {
        useDoubleDispatchGuard()   // enable the journal-backed guard for this repository
    }
}
```

```java
final class OrdersRepository extends AggregateRepository<OrderId, Order, OrderState> {
    OrdersRepository() {
        useDoubleDispatchGuard();   // enable the journal-backed guard for this repository
    }
}
```

When enabled, each dispatch scans the last `eventHistoryDepth()` journal events (default 100)
rather than "everything since the last snapshot"; high-throughput aggregates that enable it
should tune `eventHistoryDepth`. With the guard off (the default), a redelivery after a JVM restart
or cache eviction outside the delivery `deduplicationWindow` could apply a state mutation
twice, since state now changes directly in the handler — so size that window accordingly.

## 6. Recent-history access states its window

Business logic that reads recent history now states how far back it looks, in events (D10):

```kotlin
protected fun eventHistoryBackward(depth: Int): Iterator<Event>
protected fun eventHistoryContains(depth: Int, predicate: Predicate<Event>): Boolean
```

```java
protected final Iterator<Event> eventHistoryBackward(int depth);
protected final boolean eventHistoryContains(int depth, Predicate<Event> predicate);
```

The `event` qualifier tells the journal reads apart from the state history reads
(`stateAt(Timestamp)`, `stateHistoryBackward(depth)`) available when the repository
records the state history.

The count is **events**, not commands — after the version change above, one command may emit
several events sharing one version. History is loaded lazily from the journal tail, sized to
the request.

The parameterless `historyBackward()` and `historyContains(Predicate)` are **removed**
(as of `2.0.0-SNAPSHOT.880`). While deprecated, they read the last 100 events, regardless of
any `setEventHistoryDepth(n)` you configured. Move to the explicit forms and state the window
your logic needs; `eventHistoryBackward(100)` keeps the window the parameterless form had.

## 7. Snapshot configuration is removed

Snapshots no longer exist, so their configuration is gone (not merely deprecated):

| Removed | Replacement |
|---------|-------------|
| `AggregateRepository.setSnapshotTrigger(int)` | `AggregateRepository.setEventHistoryDepth(int)` |
| `AggregateRepository.snapshotTrigger()` | `AggregateRepository.eventHistoryDepth()` |
| `Aggregate.toSnapshot()` | — (loading reads the state record) |

The `Snapshot` and `AggregateHistory` proto messages are **retained** for journal wire
compatibility (`AggregateHistory` is superseded by the plain `core.Event` journal — §9).
Snapshot-index journal trimming (`AggregateStorage.truncateOlderThan`) is **removed**:
it could only ever trim by snapshot positions, and the current journal contains no
snapshots. Its replacement is **time-based truncation**, which the `Application` runs.

```kotlin
// Delete the journal events older than the time, for all aggregates.
application.truncateEventHistory(olderThan)

// Do the same for the aggregates of one class.
application.truncateEventHistory(Order::class.java, olderThan)
```

```java
// Delete the journal events older than the time, for all aggregates.
application.truncateEventHistory(olderThan);

// Do the same for the aggregates of one class.
application.truncateEventHistory(Order.class, olderThan);
```

The function without a class also covers process managers, but only those whose repositories
record the event history now. The function with a class covers any process manager class, since
the events recorded earlier may remain. In a multi-tenant Bounded Context, both functions truncate
the journals of all the tenants from the tenant index.

These functions are available since `2.0.0-SNAPSHOT.1081`. In earlier versions, call
`eventStorage().truncate(olderThan)` from a method of the repository class.

The journal is append-only on the write path, so production systems run the truncation
as periodic maintenance. When the opt-in `DoubleDispatchGuard` is enabled (§5), never pick
a timestamp that could cut into the guard's window of the `eventHistoryDepth` most
recent events, so the deduplication stays intact.

The state history is truncated for one entity class at a time. The class may be of any entities
whose repository records their states, not only of aggregates:

```kotlin
application.truncateStateHistory(Order::class.java, olderThan)
```

```java
application.truncateStateHistory(Order.class, olderThan);
```

The state that an entity had at the given time may be deleted too, if it was recorded earlier.
So choose the time with a margin if the entities look up their past states.

## 8. Data caveat — `NONE`-visibility aggregates are a hard break

Read this before upgrading a running system.

Because the persisted state record is now the source of truth, an aggregate can only be
loaded if it **has** a materialized state record. Before this release, state was persisted
only for aggregates that were **visible for querying** (`(entity).visibility != NONE`). An
aggregate whose state message is `(entity).visibility = NONE` and that relied on event replay
has **no materialized state** — no snapshot and no pre-cutover state record. Such aggregates
are a **hard break** on upgrade, and **no migration tooling is shipped** to close the gap
(product decision — Spine 2.x is pre-GA).

Aggregate data written by **Spine 1.x** is in the same position. Spine 1.x kept the states of
the aggregates visible for querying in `Mirror` projections of the System context, and the
`MirrorMigration` assistant copied them into the state records. `2.0.0-SNAPSHOT.650` removes
both. To keep such data, run `MirrorMigration` with `2.0.0-SNAPSHOT.640` or an earlier
snapshot before you upgrade further: it writes to the same per-aggregate storage that this
release reads. After the migration, nothing reads the `Mirror` record storage anymore, and you
can drop it.

Going forward the problem cannot recur: state persistence is decoupled from visibility, so
every aggregate's business state is now stored unconditionally. `queryingEnabled` continues
to gate only the read-side query exposure, not whether state is stored. But this fixes new
data only; it cannot reconstruct state that was never persisted before the cutover.

## 9. The journal moves to the entity level

Events are emitted by entities, not by aggregates alone, so the journal types now live at
the entity level. Initially they serve aggregates; `ProcessManager` journaling is planned
as a follow-up.

| Superseded | Replacement |
|------------|-------------|
| `AggregateHistory` | the plain `core.Event` journal — no wrapper type; reads return `List<Event>` |
| `AggregateEventRecord` | the `core.Event` itself — events are journaled as-is, no wrapper |
| `AggregateEventRecordId` | the `core.EventId` of the stored event — no dedicated id type |
| `AggregateEventStorage` | `io.spine.server.entity.storage.EntityEventStorage` |
| `AggregateEventRecordColumn` | `io.spine.server.entity.storage.EntityEventColumns` |
| `StorageFactory.createAggregateEventStorage` | `StorageFactory.createEntityEventStorage` |

The journal stores plain `Event`s; the emitting entity, the event time, and the event
version are exposed for querying as columns derived from the event context.
The latest aggregate state lives in a plain `EntityRecordStorage` — the same storage type
serving every record-based repository — while the recent events are read from the journal
owned by `AggregateRepository` (the former `AggregateStorage` is dissolved; see the quick
reference below). Storage vendors implement the same `RecordStorage`-level SPI as before —
this is a recompile against the new types, not a rewrite.

Of the superseded API, only the **proto messages remain** (marked `deprecated`, for wire
compatibility). The storage-level classes — `AggregateEventStorage`,
`AggregateEventRecordColumn`, `StorageFactory.createAggregateEventStorage` — and the
snapshot-index `AggregateStorage.truncateOlderThan` trimming are **removed**: org-wide
usage research found no production callers, and the trimming could only operate on
pre-cutover journals. The current journal is trimmed by the time-based
`Application.truncateEventHistory(olderThan)` instead (§7).

**Data caveat — pre-upgrade journals become invisible to reads.** Read this before
upgrading a running system. The journal now stores plain `Event`s — a **record kind
distinct** from the legacy `AggregateEventRecord`s — so journal entries written
before the upgrade are not visible to the new reads. In particular, the `DoubleDispatchGuard`
window and `eventHistoryBackward(depth)` **start empty right after the upgrade** and refill as
new events are emitted. If the guard is your only deduplication safeguard, configure a
delivery `deduplicationWindow` to cover the upgrade window (§5). As with the
`NONE`-visibility break (§8), **no migration tooling is shipped** (Spine 2.x is pre-GA).
The legacy records stay on disk as inert data; the current runtime does not read them.

## Removed and deprecated API — quick reference

**Removed** (compile errors — migrate the call site):

- `@Apply` with its `allowImport` attribute, `Applier`, and `AggregateClass.stateEvents()`
  (as of `2.0.0-SNAPSHOT.760`) → move applier bodies into `@Assign` / `@React` (§1)
- `AggregateRepository.setSnapshotTrigger(int)` / `snapshotTrigger()` → `setEventHistoryDepth` /
  `eventHistoryDepth` (§7)
- `Aggregate.toSnapshot()` (§7)
- `ImportBus`, `EventImportEndpoint`, `EventImportDispatcher`,
  `UnsupportedImportEventException`,
  `AggregateRepository.setupImportRouting` / `eventImportRouting`,
  `AggregateClass.importableEvents()` / `importsEvents()`, `BlackBox.importsEvent` (§3)
- `AggregateEventStorage`, `AggregateEventRecordColumn`,
  `StorageFactory.createAggregateEventStorage` → the entity-level journal types (§9)
- `AggregateStorage.truncateOlderThan(int)` / `(int, Timestamp)` → the time-based
  `Application.truncateEventHistory(Timestamp)` (§7, §9)
- `AggregateStorage` itself, `StorageFactory.createAggregateStorage`, and the
  `AggregateStorageTest` fixture suite → the latest state is served by a plain
  `EntityRecordStorage` (`createEntityRecordStorage`); the repository accessor is
  `recordStorage()`; vendor suites extend the published `AbstractStorageTest` /
  `DelegatingRecordStorageTest` bases (§9)
- `AggregatePart`, `AggregateRoot`, `AggregatePartRepository`, `AggregateRootDirectory`,
  `InMemoryRootDirectory`, `AggregatePartClass`, and
  `BoundedContextBuilder.setAggregateRootDirectory` (as of `2.0.0-SNAPSHOT.740`) → make
  each former part a plain `Aggregate`, and coordinate the aggregates with a `ProcessManager`
- `AggregateClass.applierOf(EventEnvelope)` (as of `2.0.0-SNAPSHOT.750`) — nothing invokes
  appliers any more, so there is no replacement
- `Aggregate.historyBackward()` / `historyContains(Predicate)` (as of `2.0.0-SNAPSHOT.880`) →
  `eventHistoryBackward(depth)` / `eventHistoryContains(depth, predicate)` (§6)
- `InboxLabel.IMPORT_EVENT` and the `EventImported` and `AggregateHistoryCorrupted` system
  events (as of `2.0.0-SNAPSHOT.880`) — nothing produced them after the cutover (§3)

**Retained for wire compatibility** (do not use in new code): the `Snapshot`,
`AggregateHistory`, `AggregateEventRecord`, and `AggregateEventRecordId` proto messages —
all marked `deprecated` in the proto.
