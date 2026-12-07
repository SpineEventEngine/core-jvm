---
slug: remove-handler-marker-interfaces
branch: claude/remove-event-subscriber-7b9df0
owner: claude
status: in-progress
started: 2026-12-07
---

## Goal

Remove the public marker interfaces that name kinds of handler classes, all in PR #1781:

- `io.spine.server.event`: `EventSubscriber` (done), `EventReactor`;
- `io.spine.server.command`: `Commander`, `Assignee`.

The markers that say what a class does with messages stay, for documentation:
`EventReceiver`, `CommandReceiver` and `EventProducer`; a new `CommandProducer` joins them.
`Whenever` stays too, as it documents the one event its classes receive.

## Context

- `EventSubscriber` declares nothing. It extends `EventReceiver`, which is empty too.
  PR #803 (2018) added it together with a `CommandHandler` interface, which no longer
  exists, and gave no reason for either.
- A Bounded Context never checks for any of them. `BoundedContextBuilder` registers
  dispatchers and repositories, so a class that only implements a marker cannot be added
  to a context, and its receptors are never called.
- The other six declare no members either. `EventReactor`, `Commander`, `CommandReceiver`
  and `Assignee` only combine other interfaces; `Whenever<E>` does not use its `E`.
  `Commander` adds `doNothing()`, a shortcut for `DoNothing.getDefaultInstance()`, which
  the owner does not count as a reason to keep it.
- Only two receptor types need anything from their target, and both need `EventProducer`:
  `EventEmitter<T extends EventProducer>` and `CommandReceptor<T extends EventProducer>`.
  `AbstractReceptor`, `Receptor`, `EventReceptor`, `VoidMethod`, `CommandingMethod`,
  `ModelClass` and `AbstractCommandHandlingClass` leave the target unbounded.
- `EventReceiver` bounds `EventReceivingClassDelegate`, `ReactorClassDelegate` and
  `EventSubscriberClass`, which call nothing on it. `Commander` extends `EventReceiver`
  only to meet the bound of the delegate in `CommanderClass`.
- Nothing checks for the interfaces at runtime. Since #1780, the handler base classes
  declare their receptors with `@Receptors`, and the checks find them by it.
- GitHub code search over `SpineEventEngine` finds none of the seven names outside
  core-jvm.
- `@React` and `@Assign` already say what `EventReactor` and `Assignee` say (`NoReaction`,
  rejections). The use cases in the Javadoc of `Commander` are documented nowhere else.

## Decision

- Receptor targets:
  - `EventReceiver` where the receptor only receives events: `SubscriberMethod`,
    `EventSubscriberMethod`, `CommandingReaction`. A first take used `Object`; the owner
    prefers `EventReceiver` as the type argument, so the interface stays.
  - `CommandReceiver` where it receives commands: `CommandSubstituter`, as at the base, and
    `AssigneeReceptor`, in place of `Assignee`. A `CommandReceiver` is an `EventProducer`,
    which `CommandReceptor` needs for rejections.
  - `EventProducer` for `EventReactorMethod`, in place of `EventReactor`.
- `EventReceivingClassDelegate` ties its `T` to the target of its receptors:
  `R extends Receptor<? super T, EventClass, ?>`. It cannot have the `EventReceiver` bound
  of the base, as `ReactorClassDelegate` extends it and serves aggregates. So:
  - `ReactorClassDelegate<T extends EventProducer>`, as `EventReactorMethod` takes one;
  - `EventSubscriberClass<S extends EventReceiver>` and `CommanderClass<C extends
    EventReceiver>` with its `delegateFor()`, as `SubscriberMethod` and
    `CommandingReaction` take one. `asCommanderClass()` keeps its bound,
    `AbstractCommander`.
  - The bound of `EventSubscriberClass` is not `AbstractSubscriber`. With it, the
    signature test fixtures would become handler classes that build their model when
    they are created, and some of them are invalid on purpose.
  - `EventReactorClass<S extends EventProducer>`, on the owner's request: it does not use
    the delegate, but holds `EventReactorMethod`s as `ReactorClassDelegate` does.
- The handler classes implement the markers that say what they do with messages, as
  documentation, receivers first (the owner's rule):
  - `AbstractSubscriber`, `Projection`: `EventReceiver`;
  - `AbstractEventReactor`: `EventReceiver, EventProducer`;
  - `AbstractAssignee`: `CommandReceiver`;
  - `SignalDispatchingEntity`: `CommandReceiver, EventReceiver`, as it dispatches both to
    the receptors of `Aggregate` and `ProcessManager`; `Aggregate` adds nothing;
  - `AbstractCommander`: `CommandReceiver, EventReceiver, CommandProducer`;
  - `ProcessManager`: `CommandProducer`.
  `EventProducer` is not listed next to `CommandReceiver`, which extends it.
- A second take dropped `EventReceiver` from `Aggregate` and `AbstractEventReactor`, as
  "an aggregate produces events, not only receives them", and then `CommandReceiver`
  with the other markers. The owner reversed both: the markers document what a class
  does, and receiving and producing are separate facts.
- `CommandProducer` is new, not restored: core-jvm never had one. It marks the classes
  with `@Command` methods. No receptor takes it, as building commands needs nothing from
  the target.
- A first take left the model classes unbounded. Once `EventReceiver` was back, the owner
  asked for the bound of `EventReceivingClassDelegate` too, which led to the bounds above.
- `Whenever<E>` stays, with `checkAcceptsOneEvent()` as its extension: the owner values it
  as the documentation of the one event its classes receive. A first take removed it and
  moved the check to `MessageDispatcher<*, *>` in `OneEventCheck.kt`; the file moved back.
  It extends `EventReceiver`, as at the base: its classes receive events by nature. A
  second take dropped the supertype, as the Javadoc of `EventReceiver` then excluded
  classes that produce events; the owner had both restored, and the Javadoc now says
  "objects that receive events", whatever else they do.
- `CommandReceptor` and `EventEmitter` keep their type parameter `T extends EventProducer`,
  although every implementation passes `EventProducer`. Dropping it was tried and undone on
  the owner's request.
- On the owner's request, the error of `checkAcceptsOneEvent()` names the class by
  `javaClass.name`, as `KClass.qualifiedName` is `null` for local and anonymous classes. It
  says "none" for a class that accepts no events, where it said "too many (0)". This
  happens when `whenever()` lacks the receptor annotation.
- The use cases from the Javadoc of `Commander` move to the Javadoc of `AbstractCommander`.
- `doNothing()` moves from `Commander` to the two classes with `@Command` methods,
  `AbstractCommander` and `ProcessManager`, as a `protected final` method: the owner wants
  the shortcut, and no overriding. An interface cannot hold a `protected` member, so it is
  not a default method of `CommandProducer`.
  A first take dropped it, and had the fixtures call `DoNothing.getDefaultInstance()`.
- `noReaction()` follows, on the owner's request: it moves from a default method of
  `EventProducer` to a `protected final` method of the classes with `@React` methods,
  `AbstractEventReactor` and `SignalDispatchingEntity` (so `Aggregate` and
  `ProcessManager`). Commanders and assignees lose it: their methods cannot return
  `NoReaction`. The deprecated `EventProducer.nothing()` is removed, also on the owner's
  request; nothing in core-jvm calls it.
- `EventSubscriberTest` keeps its name, as `EventSubscriberClass` and
  `EventSubscriberMethod` keep the term "event subscriber". Its display name no longer
  names the interface. The name `AbstractSubscriberTest` is taken by a test in
  `io.spine.server.entity`.
- A migration guide: `docs/migration/handler-marker-interfaces-removal.md`.
- The same PR; the version is `.900`, a breaking bump. `.890` went to the rename of
  `unreadReceptor()`.
- The branch was stacked on #1780, which adds `@Receptors` next to the declarations this
  change edits. #1780 merged on 2026-12-07, and the PR now targets `master`.

## Plan

- [x] Bump the version: `.890` (breaking; #1780 has `.885`).
- [x] `SubscriberMethod`, `EventSubscriberMethod`, `EventSubscriberClass`: `EventReceiver`.
- [x] `AbstractSubscriber` and `Projection` implement `EventReceiver` instead;
      delete `EventSubscriber`.
- [x] Test fixtures implement `EventReceiver`; the display name of `EventSubscriberTest`.
- [x] Verify with `./gradlew build dokkaGenerate`.
- [x] Run `pre-pr`, push, and open the PR stacked on #1780.
- [x] Retype the receptors; drop the bounds of the model classes.
- [x] Base classes: `EventProducer` or nothing in place of the markers.
- [x] Delete the five interfaces besides `EventReceiver`. Move the use cases of
      `Commander` to `AbstractCommander`.
      Reword the docs that link the interfaces: `EventDispatcher`, `EventReactorClass`,
      `CommanderClass`, `AssigneeClass`, `SignalDispatchingEntity`,
      `SingleCommandAssignee`, `CreationRetry`.
- [x] Tests and fixtures: `EventProducer` or nothing in place of the markers; typed
      `target` fields in `CommandingReactionTest` and `EventReactorMethodTest`;
      `ReceptingClassesSpec` takes `EventProducer` as its interface without `@Receptors`;
      `doNothing()` becomes `DoNothing.getDefaultInstance()`; the test name in
      `ClientSubscriptionsSpec` stops naming `EventReactor`.
- [x] The migration guide; `event-subscriptions-in-every-context.md` stops naming
      `EventReactor`.
- [x] Merge #1780's branch, which moved; resolve `HandlerClassesSpec`.
- [x] The error of `checkAcceptsOneEvent()`: the JVM class name, and "none" for no events;
      two cases in `ReactionSpec`.
- [x] Keep `EventReceiver` as the target of the subscriber and commanding receptors.
- [x] Tie the `T` of `EventReceivingClassDelegate` to the target of its receptors; bound
      `ReactorClassDelegate`, `EventSubscriberClass` and `CommanderClass` to match;
      `EventReactorClass` too.
- [x] `./gradlew build dokkaGenerate` on the head commit; push.
- [x] PR #1781: new title and description.
- [x] Restore `Whenever` and its check, with the `EventReceiver` supertype; the guide
      and the PR description stop listing it as removed.
- [x] Restore `CommandReceiver` and add `CommandProducer`; mark the handler classes,
      receivers first; `EventReceiver` on `Aggregate` and `AbstractEventReactor` again.
- [x] `protected final doNothing()` in `AbstractCommander` and `ProcessManager`; the
      commander fixtures and `PolicySpec` call it; a case in `ProcessManagerSpec`; the guide
      and the PR description.
- [x] `protected final noReaction()` in `AbstractEventReactor` and
      `SignalDispatchingEntity`; remove it and the deprecated `nothing()` from
      `EventProducer`; the commander and assignee fixtures create `NoReaction`; the guide
      and the PR description.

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
- 2026-12-07 — the owner asked to remove the other marker interfaces in the same PR.
  Renamed this file from `remove-event-subscriber.md`.
- 2026-12-07 — removed the other interfaces; `./gradlew build dokkaGenerate` green with the
  same counts as before (`:server:test` 2989).
- 2026-12-07 — #1780's branch moved to `a80c19265d2` (five commits, among them
  `ReceptingClassesSpec` renamed to `HandlerClassesSpec`). Merged it in; one conflict in
  `HandlerClassesSpec`. Rebuild green: `:server:test` 2997 (#1780's new tests), the rest
  unchanged. The reviewers approved; applied the `review-docs` nits to the guide.
- 2026-12-07 — on the owner's request, fixed the error of `checkAcceptsOneEvent()` (class
  name and the zero count). The owner then had `T` of `CommandReceptor` and `EventEmitter`
  kept, and `EventReceiver` restored as the target type in place of `Object`.
- 2026-12-07 — the build with `EventReceiver` restored was green. On the owner's request,
  dropped `EventReceiver` from `Aggregate` and `AbstractEventReactor`; the guide now maps
  each removed interface to what the receptors of its classes need.
- 2026-12-07 — the build without `EventReceiver` on aggregates and reactors was green.
  The Javadoc of `EventReceiver` now says which methods need it; `EventDispatcher` keeps
  the wording of #1780's branch. Committed the owner's single `return` in
  `AbstractCommander.dispatchEvent()` on its own.
- 2026-12-07 — the `config` checkout was behind the recorded pointer, `d9461455`
  (`config`'s `master`, as on core-jvm's `master`). Synced the checkout to it, so the branch
  records no change to `config`.
- 2026-12-07 — pushed `b4ec0ee020f`. #1780 had merged (`301a9ed73d9`), so GitHub moved the
  PR to `master`; the diff stays at 51 files, and `.890` is above `master`'s `.885`.
  `./gradlew build dokkaGenerate` on that commit is green: `:server:test` 2999 (with the
  two new cases of `ReactionSpec`), `:client:test` 208, `:core:test` 169,
  `:server-testlib:test` 162, `:server-otel:test` 22, all passing; `:server:detekt`
  0 findings. Updated the title and the description of PR #1781.
- 2026-12-07 — on the owner's request, the bound of `EventReceivingClassDelegate` is back,
  as `R extends Receptor<? super T, EventClass, ?>`; `ReactorClassDelegate` is bounded by
  `EventProducer`, `EventSubscriberClass` and `CommanderClass` by `EventReceiver`. The class
  value of `EventSubscriberClass` narrows the raw class with `asSubclass()`, not an unchecked
  cast. `./gradlew build dokkaGenerate` green, with the same counts as above.
- 2026-12-07 — merged the owner's merge of `master` from the remote branch (no file
  changes) and pushed `95e68f0cd53`. On the owner's request, `EventReactorClass` is bounded
  by `EventProducer`, its class value narrowing the raw class with `asSubclass()`.
- 2026-12-07 — on the owner's request, restored `Whenever` and its check: its value is the
  documentation of the one event its classes receive. `OneEventCheck.kt` moved back to
  `Whenever.kt` (`git mv`); the check keeps the fixed message. `Whenever` no longer extends
  `EventReceiver`, so `Reaction` stays an `EventProducer` only.
- 2026-12-07 — retitled PR #1781 "Remove five marker interfaces of handler classes". On the
  owner's request, `Whenever` extends `EventReceiver` again, and the Javadoc of
  `EventReceiver` no longer excludes classes that produce events.
- 2026-12-07 — on the owner's request, the markers document what each handler class does
  with messages: `CommandReceiver` is back (identical to the base, as is
  `CommandSubstituter`), `CommandProducer` is new, `Aggregate` and `AbstractEventReactor`
  are `EventReceiver`s again, and the classes list receivers first. Four interfaces are
  removed now; the guide, the PR description and its title follow.
- 2026-12-07 — on the owner's request, `EventReceiver` moved up from `Aggregate` and
  `ProcessManager` to `SignalDispatchingEntity`, which dispatches events to both.
- 2026-12-07 — on the owner's request, `doNothing()` is back as a `protected final` method of
  `AbstractCommander` and `ProcessManager`. Its doc names events and rejections: a method
  that substitutes a command cannot return `DoNothing`, as `CommandAcceptingSignature`
  rejects the return type, and `CommandSubstituter` fails on an empty result.
- 2026-12-07 — on the owner's request, `noReaction()` moved from `EventProducer` to
  `protected final` methods of `AbstractEventReactor` and `SignalDispatchingEntity`, and
  the deprecated `nothing()` was removed. `InvalidCommander`, `InvalidAssignee` and
  `AssigneeReturnsNothing` create `NoReaction` themselves.
- 2026-12-07 — re-bumped to `.900` on the owner's approval: the owner gave `.890` to the
  breaking rename of `unreadReceptor()` to `unsupportedReceptor()`
  (`claude/unsupported-receptor-534ba7`), which merges and publishes first. The migration
  guide names `.900`.
