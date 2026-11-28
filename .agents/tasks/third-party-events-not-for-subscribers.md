---
slug: third-party-events-not-for-subscribers
branch: claude/event-subscriptions-fan-out-fix-a10805
owner: claude
status: in-progress
started: 2026-11-27
---

## Goal

Document that client subscriptions do not get the events that a `ThirdPartyContext` emits, and
pin it with a spec. Issue #1750 reported it as a bug; it is the intended behaviour.

## Context

- Issue: https://github.com/SpineEventEngine/core-jvm/issues/1750
- PR #1753 first made `emittedEvent()` pass the event to the `Stand` of the third-party context.
  armiol's review: the behaviour is a feature, not a bug. The PR now documents the intent instead.
- An event of a third-party system is a fact of that system, not of the application. It is input
  for the Bounded Contexts that take it, which turn it into their own events and entity states.
  Clients subscribe to those. An event that no context takes goes nowhere.
- Mechanics: `emittedEvent()` publishes to the integration broker only, not to the bus of its own
  context. `EventTap` streams only the events posted in its context, not the ones that came from
  another context (PR #1272: a subscription to an event type is kept in every context, and each
  subscriber must get an event once). So no context streams a third-party event.
- The branch merged `master` after #1752 (`9f7eb99d1e6`).

## Decisions

1. `emittedEvent()` stays as on `master`: broker only.
2. The intent is written in the `ThirdPartyContext` class KDoc, both `emittedEvent()` overloads,
   the `SubscriptionService` class Javadoc, and the `EventTap` Javadoc (for maintainers).
3. `ThirdPartyContextSubscriptionSpec` checks that subscribers get no third-party events, with or
   without a context that reacts to them, and do get the events a context posts in reaction.
   With the reverted `Stand` call, the two negative cases fail.
4. Kept from the first version of the PR, as they do not depend on the delivery:
   - `ThirdPartyContext` keeps its `name` and tenancy instead of a `BoundedContextBuilder`;
     `Application.Builder.add()` gets a builder from `newBuilder()`.
   - Emitting from a closed `ThirdPartyContext` throws `IllegalStateException`, as `close()` says.
   - `UpdateHandler` guards matching an event against the filters of a target: a filter whose
     value cannot be compared to the field (`gt("text", 42)`) no longer stops the event from
     reaching the other subscriptions to its type (`StandFilterFailureSpec`).
5. Version `.821`, no migration guide: no API change.
6. Not here: a subscription is still kept in a third-party context whose tenancy fits the topic.
   It never gets anything; leaving such contexts out of the fan-out is a separate change.

## Plan

- [x] Rewrite `ThirdPartyContextSubscriptionSpec`; check that it fails with the `Stand` call.
- [x] Revert the `Stand` call; document the intent (decision 2).
- [x] `./gradlew build dokkaGenerate`; `review-docs`, `spine-code-review`, `kotlin-engineer`.
- [ ] Push to PR #1753; update its title and description (`Closes #1750`).
- [ ] Delete this file on merge.
