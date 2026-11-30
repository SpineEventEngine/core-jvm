---
slug: receptors-from-every-context
branch: claude/remove-external-1748
owner: claude
status: in-progress
started: 2026-11-28
---

## Goal

A receptor takes the events of its type no matter which Bounded Context posts them.
A context asks the integration broker for every event type its receptors take.
`@External` is deprecated and has no effect. Issue #1748.

## Context

- Issue: https://github.com/SpineEventEngine/core-jvm/issues/1748
- Base: `origin/master` `861104b0cc1` (#1752 merged, `2.0.0-SNAPSHOT.820`).
- Owner's decisions (2026-11-28): a receptor does not care where an event comes from;
  no origin filter replaces `@External`; `@External` is deprecated in this PR, not removed.
  Events of a `ThirdPartyContext` are not passed to client subscriptions (#1753, folded in
  below); they still reach receptors through the broker.
- Today `ExternalAttribute` reads `@External` off the first parameter. Model classes split their
  event classes into domestic and external sets (`EventReceivingClassDelegate`,
  `EventReactorClass`, `CommanderClass`, `ProcessManagerClass`). Repositories and
  `AbstractSubscriber`/`AbstractEventReactor`/`AbstractCommander` return those sets
  from `EventDispatcher.domesticEventClasses()`/`externalEventClasses()`.
  `EventDispatcherRegistry.attributeFilter()` sends an external event only to dispatchers that
  list its class as external, a domestic one only to those that list it as domestic.
  `BoundedContext.registerWithBuses()` registers a dispatcher with the broker only if it has
  external classes; `EventsExchange` asks the broker for those classes.
- `EventSubscriberMethod` throws `SignalOriginMismatchError` when the origin of an event does
  not match the flag. `StateSubscriberMethod` works the origin out from `@BoundedContext`
  (`BoundedContextNames.contextOf()`) and only checks that the annotation agrees.
  `CommanderClass` throws `ExternalCommandReceiverMethodError` for `@External` commands.
- `ExternalAttribute` is the only `Attribute` there is.
- `@External` is used in 34 files here (all but 4 are tests or fixtures). Outside this repo:
  `compiler` (14 files), `core-jvm-compiler` (17), `validation` (17), `documentation` (4),
  `spine.io` (1).

## Decisions (proposed)

1. **Event receptors take events from everywhere.** Subscribers, reactors, and commanders that
   take events list every event class they take as both domestic and external. So a context
   asks the broker for all of them, and gets its own events through its buses as now.
2. **State subscriptions keep their origin, worked out without the annotation.** A state
   subscriber takes `EntityStateChanged` of its own context when its state type belongs to
   its context, or of other contexts when the type belongs to another one, worked out from
   `@BoundedContext` as now. The broker's unit is the event type `EntityStateChanged`, not the
   state type. Taking it from everywhere would make every System context publish all its
   `EntityStateChanged` events, and every receiving context store them. A state type has
   one serving context, so the origin worked out is reliable.
3. **The dispatcher layer keeps the domestic/external split.** The framework's own
   dispatchers need it: `DomesticEventPublisher` must never publish an event that came from
   another context, or events would echo between contexts; the blackbox probes
   (`FailedHandlerGuard`, `UnsupportedCommandGuard`, `DiagnosticLog`) watch only their own
   context. `EventDispatcherRegistry.attributeFilter()` stays as it is.
4. **System contexts don't ask the broker.** Their repositories (catch-up, shard maintenance,
   command log, tracing) must see only the events of their own domain context. Today they are
   all domestic; decision 1 would make them ask for every class. Guard it in
   `BoundedContext.registerWithBuses()` and the matching unregistration.
5. **Deprecate `@External`.** Plain `@Deprecated` with a Javadoc that it has no effect and
   that receptors take events from every context. The framework stops reading it.
6. **Remove what has no use left** (public types of `io.spine.server.model`, so breaking):
   `ExternalAttribute` with the `Attribute` machinery (`Attribute`, `Receptor.attributes()`,
   `AbstractReceptor.attributeSuppliers()`), `Receptor.isExternal()`/`isDomestic()`/
   `ensureExternalMatch()`, `SignalOriginMismatchError`, `ExternalCommandReceiverMethodError`,
   and `CommanderClass.validateExternalMethods()`. The errors could never be thrown again.
7. **Consequence, no code:** a domain receptor of a System event type, such as
   `HandlerFailedUnexpectedly`, also gets those events from the System contexts of other
   domain contexts.

## Found while implementing

- `EventsExchange.publish()` skipped every event type the context itself subscribes to
  through the broker, as a guard against echo. It assumed one producer per type, so a context
  that both posts and takes a type never published its own events. It now skips only events
  that came from another context (`event.isExternal()`).
- `@AcceptsExternal` (source-retention marker on `@Subscribe`, `@React`, `@Command`) lost its
  meaning too: deprecated and removed from the three annotations.
- Dispatchers that must watch only their own context override `externalEventClasses()` to
  empty: `DiagnosticLog` (blackbox probe; otherwise it also tried to unregister from a closed
  transport) and the test `RequestEventMonitor`.
- `DocumentRepository` (test fixture) routes `DocumentImported` by ID: the default route takes
  the producer ID, which for a third-party event is the third-party context.
- Review (spine-code-review): all receptors of a class in a context share one broker observer,
  so unregistering one dispatcher (only `removeProbe()` does it) dropped the observer for all.
  `EventsExchange` now counts the registrations per class and removes the observer with
  the last one.
- Mutation-checked: without the System guard, the System-context case of
  `EventsOfEveryContextSpec` fails; without the `EventsExchange` publish fix, the
  several-producers case fails; without the registration count, the probe case fails.
- Migration guide: `docs/migration/receptors-take-events-from-every-context.md`.
- Owner (2026-11-28): `EventReceiverClass` keeps only `events()`; the origin sets stay on
  `EventSubscriberClass` and `ProjectionClass` (state subscriptions), and
  `EventDispatcher`/`EventDispatcherDelegate` default their origin methods to all the event
  classes, so reactors, commanders, and the repositories of aggregates and process managers
  no longer override them (and may now override `externalEventClasses()` to opt out).
- Owner (2026-11-28, later): `EventDispatcherDelegate` loses `domesticEvents()`, `externalEvents()`,
  and `dispatchesExternalEvents()`; `DelegatingEventDispatcher` uses the `EventDispatcher` defaults.
  Commanders, like projections, always take the events of every context.

## Folded in from PR #1753 (2026-11-30)

The owner asked to bring the changes of #1753 (`Closes #1750`) into this PR. It touched none of
the files changed here, except the version and the dependency reports, which stay at `.830`.

- Client subscriptions do not get the events of a `ThirdPartyContext`, by design: written in
  the docs of `ThirdPartyContext` and both `emittedEvent()` overloads, `SubscriptionService`,
  and `EventTap`; pinned by `ThirdPartyContextSubscriptionSpec`.
- `ThirdPartyContext` keeps its name and tenancy instead of a `BoundedContextBuilder`;
  `Application.Builder.add()` gets a builder from `newBuilder()`.
- Emitting from a closed `ThirdPartyContext` throws `IllegalStateException`, as `close()` says.
- `UpdateHandler` logs a filter that fails to match an event (`gt("text", 42)` on a string
  field), so the event still reaches the other subscriptions to its type
  (`StandFilterFailureSpec`).
- Not here: a subscription is still kept in a third-party context whose tenancy fits the topic
  (#1755).

## State updates by state type; `@BoundedContext` deprecated (2026-11-30)

Owner: state subscriptions must not depend on `@BoundedContext`. A context knows everything once
it is built, so a subscriber declares the states it wants, and the serving context publishes them.

- Found: the origin of a state subscription compared the `@BoundedContext` annotations of the
  subscriber class and of the state type, never the contexts they were registered in. A missing
  or mismatching annotation lost the updates silently. `StateSubscriberMethod` was the only
  reader of the annotation; nothing generates it, and no other 2.x repository reads it.
- Found: all state updates crossed contexts on the ONE channel of `EntityStateChanged`, so a
  single external state subscription made every System context publish all its updates, which
  the receiver stored and reported as `UnsupportedEventReceived`.
- Now each state type has a broker channel named after it (`ChannelId.target_type` = the state
  type URL; no proto field change). `BusAdapter` registers a `StateUpdatePublisher` (Kotlin) for
  a wanted state type; it passes on only updates whose `entity.type_url` matches. A context asks
  for every state type its subscribers take, local or not: its own System context ignores its
  requests, so local states add no traffic and are never delivered twice.
- `EventDispatcher`: `domesticEventClasses()`, `externalEventClasses()` and
  `dispatchesExternalEvents()` gave way to `takesEventsOfOtherContexts()` (opt-out) and
  `stateClasses()`. The model keeps only `events()` and `states()` (`StateSubscribingClass`,
  now implemented by `EventSubscriberClass` too).
- A dispatcher that takes `EntityStateChanged` itself, and no states, still asks for the plain
  channel, so it gets every update of every context.
- `@BoundedContext` deprecated (no effect); `BoundedContextNames.contextOf()` removed;
  `core` no longer depends on `reflect`; fixtures and the System `package-info` drop it.
- Owner (2026-11-30, later): `stateClasses()` moved off `EventDispatcher` into the internal
  `StateUpdateDispatcher` (Kotlin), implemented by the only dispatchers that can take states:
  `AbstractSubscriber` and `ProjectionRepository` (process managers cannot subscribe to states).
  `AbstractEventSubscriber` renamed to `AbstractSubscriber` (no other 2.x repo uses it), and
  `AsyncEventSubscriber` to `AsyncSubscriber`, so the name follows its abstract base.
- Copilot found a duplicate: a context with a state subscriber and a separate receptor of
  `EntityStateChanged` observed both channels. `EventsExchange` now observes only the plain
  channel while such a receptor is registered; `IntegrationBroker.unregister()` re-announces
  the wanted types.
- `StateUpdatesOfEveryContextSpec`; mutation-checked: a publisher passing every update, asking
  for the plain channel, and dropping the per-channel tracking each fail a case.

## Steps

1. Model: drop `ExternalAttribute` and the attribute machinery; `StateSubscriberMethod`
   keeps its worked-out origin as its own method; drop the mismatch checks and errors.
2. Model classes: compute the domestic and external event sets by decisions 1 and 2;
   `extractStates()` uses the state subscriber's origin.
3. `BoundedContext`: System contexts skip the broker (decision 4); update the docs of
   registration.
4. Deprecate `@External`; rewrite the docs that tell users to use it (`IntegrationBroker`,
   `Command`, `EventDispatcher`, `EventDispatcherRegistry`, `EventReceiverClass`,
   `docs/migration/aggregates-without-event-sourcing.md`). The ADR stays as history.
5. Tests: delete the origin-mismatch and external-command cases with their fixtures; drop
   `@External` from the other fixtures; rewrite broker tests that expect a receptor to miss
   events of the other origin.
6. Version bump (`bump-version`, next free number: `.830`, as #1753 holds `.821`), reports.
7. `./config/pull` and its commit, then pre-PR checks.

## New tests

- A receptor without `@External` gets an event posted in its own context and one posted in
  another context: subscriber, reactor, commander, process manager, projection.
- Two contexts post one event type: a receptor in a third context, and one in a posting
  context, get each event once.
- An event that came from another context is not published again (no echo).
- A receptor still marked with the deprecated `@External` gets domestic events.
- A state subscriber of another context's state type, without `@External`, gets its updates.
- A System context asks the broker for nothing.

## Verification

- `./gradlew build` (code change), `dokkaGenerate`, `detektTestFixtures` report grep.
- Reviewers: `kotlin-engineer`, `spine-code-review`, `review-docs`.

## Follow-ups (after merge, not in this PR)

- Drop `@External` from `compiler`, `core-jvm-compiler`, `validation`, `documentation`,
  `spine.io`; the Compiler's `View` docs tell users to mark `protoc` events with it.
- Revise the text of #1748 again: state subscriptions no longer use `@BoundedContext`.
- Compiler: `backend/.../ConfigurationContextSpec.kt` overrides the removed dispatcher methods
  and calls the removed `EventClass.emptySet()`.
- `delivery`: the demo `package-info` uses `@BoundedContext`.
- `documentation`: the quick-start says `@BoundedContext` "is needed for routing events".
- #1758 (owner, 2026-11-30): keep the visibility behavior; document the server-side rules there,
  not in `core` (`@Subscribe` is shared with clients, which have no `InsufficientVisibilityError`,
  and must not repeat the `Visibility` enum). Here only the internal `EntityVisibility` says it.
  The `Visibility` option docs in `base-libraries` speak only of clients and queries.
