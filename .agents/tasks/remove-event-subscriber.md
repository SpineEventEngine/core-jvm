---
slug: remove-event-subscriber
branch: claude/remove-event-subscriber-7b9df0
owner: claude
status: in-progress
started: 2026-12-07
---

## Goal

Remove the public marker interface `io.spine.server.event.EventSubscriber`.

## Context

- `EventSubscriber` declares nothing. It extends `EventReceiver`, which is empty too.
  PR #803 (2018) added it together with a `CommandHandler` interface, which no longer
  exists, and gave no reason for either.
- A Bounded Context never checks for it. `BoundedContextBuilder` registers only
  `EventDispatcher`s and repositories, so a class that only implements `EventSubscriber`
  cannot be added to a context, and its `@Subscribe` methods are never called.
- Its one use is the target type of the subscriber receptors: `SubscriberMethod`
  and `EventSubscriberMethod`. It is also the bound of `EventSubscriberClass`. That type
  lets `AbstractSubscriber` and `Projection`, two unrelated hierarchies, pass `this` to
  `method.invoke(this, event)`.
- `EventReceiver` serves the same purpose. `CommandingReaction` already uses it as its
  target type.
- Since #1780, the handler base classes declare their receptors with `@Receptors`. So
  the marker no longer describes anything the framework acts on.
- GitHub code search over `SpineEventEngine` finds no other user of the interface.

## Decision

- The subscriber receptors and `EventSubscriberClass` take `EventReceiver`.
  - The bound of `EventSubscriberClass` is not `AbstractSubscriber`. With it, the
    signature test fixtures would become handler classes that build their model when
    they are created, and some of them are invalid on purpose.
- `EventReactor` and `Commander` stay. They carry content (`EventProducer`, `doNothing()`)
  and bound other model classes.
- `EventSubscriberTest` keeps its name, as `EventSubscriberClass` and
  `EventSubscriberMethod` keep the term "event subscriber". Its display name no longer
  names the interface. The name `AbstractSubscriberTest` is taken by a test in
  `io.spine.server.entity`.
- The branch is stacked on #1780, which adds `@Receptors` next to the declarations this
  change edits.

## Plan

- [x] Bump the version: `.890` (breaking; #1780 has `.885`).
- [x] `SubscriberMethod`, `EventSubscriberMethod`, `EventSubscriberClass`: `EventReceiver`.
- [x] `AbstractSubscriber` and `Projection` implement `EventReceiver` instead;
      delete the interface.
- [x] Test fixtures implement `EventReceiver`; the display name of `EventSubscriberTest`.
- [x] Verify with `./gradlew build dokkaGenerate`.
- [x] Run `pre-pr`, push, and open the PR stacked on #1780.

## Log

- 2026-12-07 — branch cut from `origin/claude/reject-subscribe-in-procman-3cf975`
  (`5508858e78a`, `.885`).
- 2026-12-07 — the first build failed: `Projection` and `AbstractSubscriber` need
  `EventReceiver` among their supertypes, as the receptors take it. With that,
  `./gradlew build dokkaGenerate` is green: `:server:test` 2989 (unchanged),
  `:client:test` 208, `:core:test` 169, `:server-testlib:test` 162, `:server-otel:test` 22,
  all passing; `:server:detekt` 0 findings.
- 2026-12-07 — `pre-pr` passed against #1780's branch: the rerun build gave the same test
  counts; `spine-code-review`, `kotlin-engineer` and `review-docs` approved with nothing
  to fix. Opened PR #1781 from `claude/remove-event-subscriber-7b9df0`.
