---
slug: remove-event-validation-error
branch: claude/issue-1726-fix-f25495
owner: claude
status: in-progress
started: 2026-12-01
---

## Goal

Remove `spine.core.EventValidationError` from `event.proto`, in the same way PR #1761
removes `CommandValidationError`. Then survey the unused code and report it, so the owner
decides what to remove.

## Context

`EventValidationError` has three values. Two are used, and one is not:

- `DUPLICATE_EVENT`: `DoubleDispatchGuard.check(event)` returns an `Error` with the type
  `EventValidationError` (the simple name) and this code. `EntityLifecycle` recognizes it,
  posts `CannotDispatchDuplicateEvent`, and does not post `HandlerFailedUnexpectedly`.
- `UNSUPPORTED_EVENT`: only `Projection` uses it, when none of its subscribers accepts the
  event (a `@Where` filter rejects it). The outcome is erroneous, so `EntityLifecycle` posts
  `HandlerFailedUnexpectedly`, and `DeliveryMonitor.onReceptionFailure()` sees a failure.
  Live delivery never gets there: `ProjectionRepository.canDispatch()` applies the filters
  before routing. A catch-up does: `ProjectionRepository.sendToCatchingUp()` routes every
  historical event of a subscribed type without asking `canDispatch()`.
  Every other event receiver already returns an `ignored` outcome in this case:
  `Aggregate`, `ProcessManager`, `AbstractSubscriber`, `AbstractEventReactor`,
  `AbstractCommander` (`Ignored.ignored()` or `DispatchOutcomes.ignored()`).
- `INVALID_EVENT`: not used. `EventValidator` reports with `ValidationError`.

No `.proto` field has the type `EventValidationError`, so stored data is not affected.

## Decision

- A duplicate event gets the treatment of a duplicate command: the `Error` type is the full
  name of `CannotDispatchDuplicateEvent`, with no code. `DoubleDispatchGuard.isDuplicateEvent()`
  recognizes it, and `EntityLifecycle` asks the guard.
- A projection returns `Ignored.ignored(thisClass(), event)` for an event that none of its
  subscribers accepts, as the other receivers do. This changes behavior during a catch-up:
  an event that the filters reject is no longer reported as a handler failure (no
  `HandlerFailedUnexpectedly`, no `DeliveryMonitor.onReceptionFailure()`).
- The work goes into PR #1761 (still `.850`, breaking), retitled to name both enums.

## Plan

- [x] `DoubleDispatchGuard`: type the duplicate-event error by `CannotDispatchDuplicateEvent`;
      add `isDuplicateEvent(error)`.
- [x] `EntityLifecycle.postIfDuplicateEvent`: use `isDuplicateEvent`.
- [x] `Projection.unhandledEvent`: return an `ignored` outcome.
- [x] `event.proto`: remove `EventValidationError`.
- [x] Specs: `DoubleDispatchGuardSpec` (event case); `ProjectionSpec` checks the `ignored`
      outcome and no `HandlerFailedUnexpectedly`; a duplicate event is not a handler failure.
- [ ] Docs: the PR body, this task file, and the `remove-command-validation-error` task file.
- [ ] Verify with `./gradlew clean build dokkaGenerate`; review; commit; push.
- [x] Survey unused code in the `core`, `client`, and `server` production sources: list the
      declarations with no callers in this repository, check each against the other
      SpineEventEngine repositories, and report them. Filed as #1762, out of this PR's scope.

## Log

- 2026-12-01 — planned after the uses were mapped; the owner chose removal.
- 2026-12-01 — code and specs changed; `./gradlew clean build dokkaGenerate` green
  (2796 `:server` tests); reviews by `spine-code-review` and `review-docs` addressed.
- 2026-12-01 — the unused-code survey went to its own issue, #1762.
- 2026-12-01 — filtering the events of a catch-up before routing went to its own issue, #1763.
- 2026-12-01 — `Projection` logs an ignored event at the debug level (not entity-state updates),
  as `AbstractSubscriber` does. `Projection` implements `WithLogging`, as `ProcessManager` does.
