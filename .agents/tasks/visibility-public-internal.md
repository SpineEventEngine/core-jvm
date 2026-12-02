---
slug: visibility-public-internal
branch: claude/visibility-enum-refactor-a0cc2c
owner: claude
status: in-progress
started: 2026-12-01
---

## Goal

Let the receptors of the serving Bounded Context read any entity state, while other contexts and
clients read only the states that are not internal. Issue #1758, PR #1769. Closes
core-jvm-compiler#137 as not planned.

## Context

- Until now `DEFAULT` (0) meant `FULL` for projections and `NONE` for any other kind. `NONE`
  blocked everyone, the serving context included: `StateSubscriberSpec` threw
  `InsufficientVisibilityError` while building the model of the subscriber class, and
  `EntityStateChangedFilter` dropped `EntityStateChanged` for the entity.
- A subscriber class cannot know at model-building time which context it will be registered in,
  nor which context serves the state. So "same context" can be checked only by the context.
- Other contexts get state updates through `IntegrationBroker`: `StateUpdatePublisher` per state
  type, and `DomesticEventPublisher` for receptors taking raw `EntityStateChanged` events.
- `ServiceDelegate` already refuses client-API requests for internal types (`isInternal(Class)`
  of Base).

## Decisions

The first design (2026-12-01) added `PUBLIC`/`INTERNAL` levels to `(entity).visibility`. On
2026-12-02 the owner adopted armiol's suggestion on base-libraries#976 instead:

1. **`(entity).visibility` is deprecated** — the field, the enum, and every value; the enum keeps
   `master`'s constants. `(internal_type)` marks the states that stay inside their context.
2. **One rule, in Base.** `Descriptor.isEffectivelyInternal()`, cached per class behind
   `Class.isInternal()`. The first rule that applies wins: `(internal_type)`; the deprecated
   visibility (`NONE` internal; `SUBSCRIBE`/`QUERY`/`FULL` not; `DEFAULT` no effect);
   `(internal_all)`; otherwise not internal. The `@Internal` annotation is ignored at runtime.
3. **Not internal is the default** for every kind of entity (breaking for aggregates, process
   managers, and entities that relied on the `NONE` default).
4. **No new cross-context query path.** Other contexts subscribe through the broker. Entities
   query their own context with `select()`. The client API never serves internal states,
   whoever calls it.
5. **Fail fast + broker guard.** Building a context fails with `InsufficientVisibilityError` if
   one of its receptors subscribes to an internal state that the context does not serve. The
   broker never publishes updates of internal states, on either channel, nor the system events
   that carry them: `EventDispatchedToSubscriber`, `EventDispatchedToReactor`, `EventImported`
   (Copilot on #1769, 2026-12-02). The same holds for every lifecycle event of an internal
   entity (`EntityLifecycleEvent`: archived, deleted, unarchived, restored, migrated), as most
   of them carry the state too. A report received from another context belongs to that
   context, with everything nested in it: that context has held back its internal states
   already, and their types may be unknown here.
6. **Warnings come from the compiler**: core-jvm-compiler#140 warns on any `(entity).visibility`.
7. **core-jvm-compiler#137 is closed as not planned**: the check depends on how contexts are
   assembled, which KSP cannot analyse with acceptable speed and complexity.
8. **The producer posts; each receiver guards itself.** No filter replaces
   `EntityStateChangedFilter`: a repository does not track who listens to its updates.
9. **No repository event filter** (2026-12-02). Once `EntityStateChanged` was posted for every
   entity, `Repository.eventFilter()` returned a filter that allowed all events, and every post
   went through it. The SPI is removed, with `io.spine.server.entity.EventFilter` and its
   implementations. `BoundedContextBuilder.addEventFilter()` stays for domain events.

## Plan (core-jvm, breaking, `.870`, Base `.470`)

- [x] Delete `EntityVisibility`; every check uses Base's `isInternal(Class)`.
- [x] `EntityClass.visibility()`, `BoundedContext.stateTypes(Visibility)`, and
      `VisibilityGuard.entityStateTypes(Visibility)` are removed.
- [x] Context check, broker guard, `Stand` validators (`isExposedState()`, `refuseInternal`).
- [x] `EntityStateChanged` posted for all entities; `EntityStateChangedFilter` removed.
- [x] `CatchUp`: `(internal_type) = true`. `ShardMaintenance` is internal through its file's
      `(internal_all)`.
- [x] Fixtures: `(internal_type) = true` for internal states; no visibility for the others.
      Deprecated values stay in `visibility_guard_test.proto` (`FULL`, `SUBSCRIBE`),
      `hidden_participant.proto` (`NONE`), and `BankAccount` (`FULL` with `(internal_type)`).
- [x] Migration guide: `docs/migration/entity-visibility-deprecation.md`.
- [x] `Repository.eventFilter()`, `EventFilter`, `EventWhiteList`, `EventBlackList`,
      `EventFieldFilter`, `CompositeEventFilter`, and `NoOpEventFilter` removed with their
      specs; the migration guide and `event-subscriptions-in-every-context.md` updated.
- [x] `FieldMasks` removed with its test and `FieldMasksTestEnv`: `EventFieldFilter` was its last
      user. The stale task file of the merged PR #1679 is deleted.
- [x] Issue #1770 filed: post events to the System context more efficiently.
- [x] `clean build dokkaGenerate`; reviewers.
- [x] Issue texts: #1758, delivery#88, documentation#101, spine-ts#30 (2026-12-02).
      core-jvm-compiler#140 already describes the new design; #141 is closed.
- [x] PR #1769 title and body, with the push.
- [x] Ready for review once base-libraries#976 is merged and Base `.470` is published.
- [ ] PR #1769 body: the event filter removal.

## Verification

- `./gradlew clean build dokkaGenerate --no-build-cache` (proto changes), `pre-pr` reviewers.
