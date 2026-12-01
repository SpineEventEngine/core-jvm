---
slug: catch-up-skips-filtered-events
branch: claude/issue-1763-fix-d3b325
owner: claude
status: planned
started: 2026-12-01
---

## Goal

Fix issue #1763: a catch-up sends a projection every historical event of a subscribed type,
including those that the `@Where` filters of its subscriber methods reject. Live delivery
never sends such events. Base: `claude/issue-1726-fix-f25495` (PR #1761, `.850`), where
`Projection.apply()` already returns an `ignored` outcome for such an event.

## Analysis

These are the answers to the questions of the issue, found by reading the code on
the base branch, and what the tests found.

- **Skip in `sendToCatchingUp()`?** Yes. `ProjectionRepository.canDispatch(envelope)` is the
  check that `DispatcherRegistry.dispatchersOf()` applies before live routing. The only other
  live check, `attributeFilter()`, concerns events of other contexts and passes for
  projections. A `CatchUpSignal` must bypass the check: no subscriber accepts it, so
  `canDispatch()` is `false` for it. The signal branch already comes first.
- **Routing.** Live delivery never routes a rejected event. A catch-up does today, so a custom
  route that fails for events its projection filters out breaks only the catch-up. Checking
  before routing removes that difference too.
- **Counting.** `instances_to_clear` is set from the targets of `CatchUpStarted`, which is a
  signal, so it does not change. The process moves on by the events it reads, not by
  the targets it hits, so a page with only rejected events still leads to the next round.
  `recordAffectedShards()` records the shards of the targets that got a historical event.
  After the fix, a target that only rejected events reach adds no shard. Such a target has
  no catch-up message in its shard to wait for. The start signal records the shards of all
  stored or requested instances, and with no instance at all, every shard is recorded.
- **Turbulence.** Live delivery writes no rejected event to an inbox. After the fix, neither
  does the catch-up. The accepted events meet their live copies and are deduplicated as
  before. The rejected ones had no live copy, so nothing changes in the deduplication.
- **State subscriptions.** `EntityStateChanged` is posted in the System context, so a domain
  event store holds it only when it comes from another context. `canDispatch()` then accepts
  only the updates of the subscribed state types (the `entity.type_url` filter of
  `StateSubscriberMethod`). The state update routing already routes other types nowhere.
  So the fix only makes the skip earlier. State subscriptions in a catch-up remain documented
  as not supported.
- **State, found by the tests.** Today a catch-up stores an empty record (the ID only) for
  each target that only rejected events reach; live delivery never creates it. The
  transaction of a fresh projection sets the ID in its state on commit, so
  `Transaction.updateStateChanged()` sees a change even though the event was ignored, and
  `ProjectionEndpoint` stores the projection. This holds for a catch-up of all and for one
  of specific IDs. After the fix, no transaction is opened for such an event.
- **Savings per rejected event and routed target.** One inbox write (`TO_CATCH_UP`), its read
  in a delivery page, one `findOrCreate()` storage read, one transaction, one debug log
  line, marking the message delivered, and its later removal. The routing call goes too,
  and so does the empty record above. The event store still returns these events,
  since the query filters by type only.
- **Unrelated gap, found while writing the tests.** `@Where` on an `int32` field fails when
  the model is built (`MissingStringifierException` for `int`): `ArgumentFilter` asks
  the registry for the primitive class. Two specs register a stringifier for `int` in
  `@BeforeAll` to work around it. The new tests filter on a `string` field instead.
- **Related, unchanged (an existing gap).** A live event for a target that got no historical
  event, arriving after the final read while the job is `FINALIZING`, is held in a shard
  that may not be among the affected ones. It waits for the next delivery run of that
  shard. This happens today for a target with no history. After the fix, it also applies
  to the targets that only rejected events reach. Not addressed here.

## Plan

- [x] Tests first, in a new `CatchUpFilteredProjectionIgTest` (based on `AbstractCatchUpIgTest`),
      with a filtered tally projection that accepts the `NumberAdded` events of one
      calculator only (`@Where` on `calculator_id`).
      New proto `spine/test/delivery/filtered_tally.proto` (one message, `FilteredTally`).
  - [x] A catch-up of all applies the accepted events and leaves the state live delivery would.
        It reports no `HandlerFailedUnexpectedly` and no `DeliveryMonitor.onReceptionFailure()`.
        It uses three shards and a page of two events, so the rejected events take
        rounds of their own.
  - [x] It sends no inbox message for a rejected event and routes only the accepted ones.
  - [x] A catch-up of specific IDs sends `CatchUpStarted` to each, including an ID that only
        rejected events reach, and completes.
  - All three failed before the fix: the second one by sending and routing the rejected
    events, the other two by the empty record of the rejected calculator.
- [x] `ProjectionRepository.sendToCatchingUp()`: return no targets for an event that
      `canDispatch()` rejects, before routing. Update its KDoc.
- [x] Bump `version.gradle.kts` above the base (`.850` → `.851`, not breaking).
- [x] `./gradlew clean build dokkaGenerate` (new proto); reviews by `spine-code-review`,
      `kotlin-engineer`, and `review-docs`.
- [x] Commit, push, and open the PR against `master`: PR #1765.

## Log

- 2026-12-01 — analysis done and plan written.
- 2026-12-01 — PR #1761 merged to master (`f5ed2fcf555`) with the same tree as the base
  branch, so the base is `master` at `.850`.
- 2026-12-01 — tests failed before the fix (three of three) and pass after it. They found
  the empty record of a target that only rejected events reach.
- 2026-12-01 — `./gradlew clean build dokkaGenerate` green (2800 `:server` tests).
  Review nits applied: a comment on the order of the branches in `sendToCatchingUp()`;
  the test uses `DiagnosticMonitor` and also checks for no `RoutingFailed`.
- 2026-12-01 — `./config/pull` changed only Base `.466` → `.465` (rolled back, nothing to
  commit). `/pre-pr` passed; PR #1765 opened against `master`.
- 2026-12-01 — the KDoc of `sendToCatchingUp()` now speaks of the events other than
  a `CatchUpSignal`, as the documentation review asked.
