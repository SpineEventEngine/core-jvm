---
slug: remove-command-validation-error
branch: claude/issue-1726-fix-f25495
owner: claude
status: in-progress
started: 2026-11-30
---

## Goal

Remove `spine.core.CommandValidationError`, as issue #1726 asks. Its last use is the
duplicate command found by the opt-in double-dispatch guard of aggregates.

## Context

- Issue: https://github.com/SpineEventEngine/core-jvm/issues/1726
- #1713 removed `QueryValidationError`, `TopicValidationError`, and
  `SubscriptionValidationError`: the services and the `CommandBus` report problems with
  `ErrorCase` and System events.
- `DoubleDispatchGuard.check(command)` returns an `Error` with the type
  `CommandValidationError` and the code `DUPLICATE_COMMAND`. The aggregate returns it in
  an erroneous `DispatchOutcome`. `AggregateEndpoint` passes it to
  `EntityLifecycle.onDispatchingFailed()`, which recognizes the duplicate by the type and
  the code, and posts the System event `CannotDispatchDuplicateCommand` instead of
  `HandlerFailedUnexpectedly`.
- The outcome must stay erroneous: `TargetDelivery` hands an erroneous outcome to the
  public `DeliveryMonitor.onReceptionFailure()`, so changing the kind of the outcome
  would change what a monitor sees. So the duplicate still needs an `Error`.

## Decision

The duplicate command gets its home in the System event that records it. The `Error`
of a duplicate command has the type `spine.system.server.CannotDispatchDuplicateCommand`
(the full name of the event type) and no code. `EntityLifecycle` recognizes the
duplicate by this type.

Considered and rejected:

- A value of `ErrorCase`: it is what a client gets, and a client never sees this error.
  The guard runs at dispatch, after the command is acknowledged.
- A new server-side enum: moves the enum instead of removing it.
- A new kind of `DispatchOutcome`, or posting the event from the endpoint: changes what
  a `DeliveryMonitor` sees, and the outcome still needs an `Error`.

Out of scope: duplicate events keep `EventValidationError.DUPLICATE_EVENT`.
`EventValidationError` is still used by `Projection` (`UNSUPPORTED_EVENT`).
spine-ts drops its copy of the enum when it adopts `ErrorCase` (as the issue says).

## Plan

- [ ] Bump the version: `.850` (breaking; `.840` is taken by #1760).
- [ ] `DoubleDispatchGuard`: type the duplicate-command error by
      `CannotDispatchDuplicateCommand`.
- [ ] `EntityLifecycle`: recognize the duplicate by that type.
- [ ] `command.proto`: remove `CommandValidationError`.
- [ ] Specs: `DoubleDispatchGuardSpec`, `AggregateRecentHistorySpec`; check in
      `AggregateSpec` that a duplicate is not also reported as a handler failure.
- [ ] Docs: the row of the scheduling-removal guide that mentions the enum.
- [ ] Verify with `./gradlew clean build dokkaGenerate`.

## Log

- 2026-11-30 — implementation started on a branch from `origin/master` (`.831`).
