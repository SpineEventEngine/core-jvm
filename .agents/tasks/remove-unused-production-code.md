---
slug: remove-unused-production-code
branch: claude/issue-1762-visibility-enum-c4b830
owner: claude
status: in-progress
started: 2026-12-02
---

## Goal

The first of two PRs for issue #1762: remove the unused production code of `core`, `client`,
and `server`, and deprecate what downstream code may still call. Breaking, `.870` -> `.880`.
The second PR removes the unused test fixtures (`remove-unused-test-fixtures.md`).

## Context

- Stacked on PR #1769 (branch `claude/visibility-enum-refactor-a0cc2c`, `.870`). The PR
  targets that branch; GitHub retargets it to `master` when #1769 merges.
- Overlap with #1769: `EntityLifecycle.java` and `EntityLifecycleSpec.kt` (#1769 added the
  spec, `098fa065cb7`, only to cover `onEventImported()` for Codecov).
- Rechecked 2026-12-02 on the base: every item of the issue is still in the tree, except
  `ExternalMessageValidationError` (removed by #1767).
- Downstream (default branches, 2026-12-02): no other repository uses the public items
  removed here. jdbc-storage no longer uses the field-mask API; gcloud-jvm has only its own
  deprecated no-op `record.FieldMaskApplier`, which does not call core. gcloud-jvm and
  jdbc-storage extend the published `DelegatingRecordStorageTest` fixture and inherit the
  removal of its field-mask cases. spine-ts copies none of the removed protos.
- Owner decisions (2026-12-02): two PRs; remove `Aggregate.historyBackward()` and
  `historyContains(Predicate)` now; amend ADR 0001 for the removals it scheduled for
  v2.0.0 final (precedent: `@Apply`, removed in #1732).
- Owner, 2026-12-01: keep the eager `format()` of the ignore reasons.
- Codecov `project` threshold is 0.05% of `src/main`. Removing tested code here
  (`MethodAccessChecker`, `EntityIdFunction`, `ResponseFormats`, the field-mask API) lowers
  coverage; removing untested dead code raises it.

## Plan

One commit per step.

- [x] 1. Dead code with no users:
  - `StateColumns`, `EntityColumns` (package-private).
  - `NothingHappened` (`EventExts.kt`); the deprecated `NoReaction` alias stays.
  - `CallerProvider.callerClass()`, `AbstractCommandHandlingClass.receptorsForType()`.
  - `Client.Builder.shutdownTimout()`.
  - `ActorRequestFactory.zoneOffset()` and `switchTimeZone(ZoneOffset, ZoneId)`.
  - `EventMixin.rootCommandId()` with its cases in `EventMixinSpec` and `EventTest`.
  - `UncommittedEvents.nonEmpty()`; `AggregateSpec` checks `list()` instead.
  - `event_lifecycle_events.proto` (`EventCausedCommand`, `EventCausedCommands`) and
    `tenant/events.proto` (`TenantAdded`): both files hold nothing else.
- [x] 2. Dead emitters of deprecated System events:
  - `EntityLifecycle.onEventImported()`, `TraceEventObserver.on(EventImported)`, and
    `EntityLifecycleSpec.kt`.
  - `EntityLifecycle.onCorruptedState()`; the unused import in `DiagnosticLogTest`.
  - Then, on 2026-12-02, remove the `EventImported` and `AggregateHistoryCorrupted` messages
    and `InboxLabel.IMPORT_EVENT` (number and name reserved) as well: no users keep the
    event stores of system contexts. The ordinal of `CATCH_UP` moves from 5 to 4 in
    jdbc-storage and gcloud-jvm, which is harmless: nothing queries `InboxColumn.label`.
    spine-ts keeps its copies of `inbox.proto` and `entity_log_events.proto` until it syncs.
- [x] 3. Code only its own tests use:
  - `MethodAccessChecker` with `MethodAccessCheckerTest` and `MethodAccessCheckerTestEnv`.
  - `EntityIdFunction` with `EntityIdFunctionTest` and `EntityIdFunctionSpec`.
  - `ResponseFormats` with `ResponseFormatsTest`.
  - `Transaction.phases()` and `phaseList`; the `TransactionTest` case
    "create phase for each dispatched message" and one assertion.
  - `EventBus.registeredEventClasses()` stays, marked `@VisibleForTesting`
    (`BusAdapterSpec` and server-testlib's `BlackBoxTest` use it).
- [x] 4. The deprecated no-op field-mask API, with the test cases that call it:
  - `FieldMaskApplier`.
  - `QueryFactory.byIdsWithMask()`, `allWithMask()`.
  - `FilteringRequest.withMask(…)` and `TargetBuilder.withMask(…)`, both overloads.
  - `StorageConverter`: the constructor that takes a `FieldMask`, `fieldMask()`,
    `withFieldMask()`.
  - `RecordStorage.read(I, FieldMask)`, `readAll(Iterable, FieldMask)`, both
    `toQuery(…, FieldMask)`; `EntityRecordStorage.readAll(Iterable, FieldMask)`;
    `RecordBasedRepository.loadAll(Iterable, FieldMask)`.
  - The field-mask cases of the `DelegatingRecordStorageTest` fixture.
  - Stay: the deprecated `field_mask` proto fields (wire), `StandTest`'s check that a mask
    in a query is ignored, and Base's `io.spine.query` `withMask()` (another repository).
- [x] 5. `Aggregate.historyBackward()` and `historyContains(Predicate)`.
- [x] 6. Merge `Ignored` into `DispatchOutcomes.ignored(ModelClass<?>, EventEnvelope)`:
  - Callers: `Aggregate`, `ProcessManager`, `Projection`, `AbstractSubscriber`; also
    `AbstractEventReactor` and `AbstractCommander`, which log the outcome's reason, so the
    reason is written in one place.
  - Delete `Ignored` and `IgnoredTest`.
- [x] 7. Deprecate, for removal once downstream code moves:
  - `StorageSpec` (in-memory; the stale `deployment` repository uses it).
  - `SingleThreadInMemTransportFactory` (and the subscriber it creates).
  - `ContextSpec.toSingleTenant()`, `TransactionalEntity.setInitialState()`,
    `EventRouting.withDefaultByProducerId()`, `SubscriptionMixin.toShortString()`.
  - Not deprecated, unlike the issue says: `EventBus.Builder.hasObserver()`. The
    `@deprecated` text of `observer()` names it, with `getObserver()`, as the replacement.
- [ ] 8. Docs: ADR 0001 (D1 retained list, D10 with the current `eventHistory*` names, the
  deprecated list) and `docs/migration/aggregates-without-event-sourcing.md` (§3, §6, §8);
  any migration note on field masks.
- [ ] 9. Verify: `./gradlew clean check dokkaGenerate`; grep that no removed name is left.
- [ ] 10. Bump `.870` -> `.880` (breaking); `./config/pull` (restore Base if rolled back);
  `./gradlew build dokkaGenerate`; commit the reports.
- [ ] 11. `/pre-pr`; open the PR against `claude/visibility-enum-refactor-a0cc2c`.
- [ ] 12. The PR says "Part of #1762". Whether #1762 stays open for the items left for
  later or they move to a new issue is the owner's call (ask before editing issues).
- [ ] Delete this file on merge.

### Left for later (stays in #1762)

- Removing what step 7 deprecates.
- `AcceptsExternal` and `External`: the v2.0 follow-ups of #1748.
- `QueryFilter` and `CompositeQueryFilter`: Chords still uses them.
- Base's `io.spine.query` `withMask()`: base-libraries and core-jvm-compiler.

## Log

- 2026-12-02 — drafted after a recheck of the issue on the #1769 head (`5816c83d25b`).
