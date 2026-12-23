---
slug: event-updates-without-context
branch: claude/heuristic-easley-363d11
owner: claude
status: in-progress
started: 2026-12-23
---

## Goal

Instances of `EventContext` do not reach client applications. A subscription to an event
type gives the client the event messages and nothing else. The server side, the `Event` and
`EventContext` types, and filtering of events by context fields stay as they are.

## Context

- `EventUpdates` in `client/src/main/proto/spine/client/subscription.proto` is the only
  client-facing message that carries `Event`. `EventUpdateHandler.extractEventUpdates()` puts
  the stored event into it as is.
- The context of such an event carries data a client must not get: the stack trace of
  a rejection (`RFactory`), the rejected command with its context, the chain of origin
  messages (`past_message.grand_origin`), and the actor's user ID, tenant, time zone, and
  language.
- The timestamp of the context is technical time. A domain event that happens at a certain
  time states it in its own field. A client that reads the context instead loses that shortcut.
- The subscription filters are matched on the server against the full event, before the
  update is built. So `EventFilter` on context fields, and the origin match that
  `EventsAfterCommand` builds for `command()`, keep working unchanged.
- Read-side filters already treat the context as a message to filter:
  `FilteringCallback.withContextFiltered()` may change or clear it, which gives an `Event`
  built with `buildPartial()`. With no context in the update this code is not needed.
- Consumers never receive the event ID, and nothing in `client/src/main` reads it. It is not
  sent either.
- `(internal_type)` is not used. It marks a type for all its users, and server-side
  application code keeps using `EventContext`. It also changes nothing in what is sent.
- No open pull requests as of 2026-12-23; `master` is at `2.0.0-SNAPSHOT.1090`.

## Plan

- [x] **Wire.** `EventUpdates` holds the packed event messages:
      `repeated google.protobuf.Any message = 2`, with field `1` reserved. No new message
      type. Update the doc of the message.
- [x] **Server: building the update.** `EventUpdateHandler.extractEventUpdates()` adds only
      the message of the event. The filters are still matched against the full event.
- [x] **Server: read-side filters.** `FilteringCallback.withEventUpdates()` applies the
      filters to the packed messages; `withContextFiltered()` and `contextField` go away.
      Remove `ReadSideFilters.applyToHeld()` and `FilterStage.applyToHeld()` if nothing else
      calls them. Fix the docs that describe filtering of the context: `ReadSideFilter.kt`,
      `ReadSideFilters.kt`, `FilteringCallback.kt`.
- [x] **Server: the context for read-side filters.** `ReadSideContext.eventContext` gives
      a filter the context of the event that a subscriber is about to get. `UpdateHandler`
      passes the event to `FilteringCallback` together with the update.
- [x] **Client: receiving.** `EventTargetObserver` unpacks the messages of the update.
      `EventConsumers` and `StateConsumers` are replaced with one `Consumers<M>`.
      `SubscriptionUpdateMixin`: remove `event(int)` and `events()`; `eventMessages()` reads
      the new field.
- [x] **Client: consumers.**
  - `EventConsumer<E>` and `StateConsumer<S>` are named kinds of `Consumer`, with no methods
    of their own. The `observe` methods accept them instead of a plain `Consumer`.
  - `SubscribedEventConsumer<E>` is `(event, subscription)`.
  - Remove `MessageConsumer`, `DelegatingConsumer`, and `EmptyContext`.
    `ConsumerErrorHandler<M>` gets a `Consumer<M>`.
  - Update the docs: the examples in `CommandRequest.kt`, `SubscribedEventConsumer.kt`,
    `SubscribingRequest.java`, and `package-info.java`.
- [x] **Tests.**
  - New cases: an update of an event subscription holds the event messages; a subscription
    with a filter on a context field still matches by the context; `command()` still gets
    only the events that originate from the command.
  - Rewrite the specs that read `Event` from an update: `SubscriptionRecordTest`,
    `SubscriptionService*Spec`, `StandFilterFailureSpec`, `SubscriptionRecordMultiTargetSpec`,
    `ThirdPartyContextSubscriptionSpec`, `StandTestEnv`, `ActivationWaiterSpec`,
    `RoutingObserverSpec`.
  - `SubscriptionRecordFilteringSpec`: replace the cases about filtering the context of
    an event with the cases about `ReadSideContext.eventContext`.
  - `SubscribedConsumerSpec`, `CommandOutcomeIgTest`: consumers without the context.
- [x] **Migration note.** `docs/migration/event-updates-without-context.md`: what a client
      gets now, the consumer signatures, what to do with code that read the context, and
      how a read-side filter gets the context of an event.
- [x] **Verify.** `./gradlew check dokkaGenerate`, with the test counts read from the report.
- [x] **Version.** `2.0.0-SNAPSHOT.1100` (breaking), then `./gradlew build` and `pre-pr`.

## Known limit

A client can still subscribe with a filter on a context field. So it can learn that a value
matches, for example the actor, without reading it. Filtering by context fields stays by
the decision of the owner (2026-12-23).

## Not here

- `spine-ts` makes the same change in its own Protobuf copies and client, in a session of
  its own. The server and its clients upgrade together.

## Open

- The name of the new field of `EventUpdates`: `message` is proposed.

## Log

- 2026-12-23 — drafted
- 2026-12-23 — implementation started
- 2026-12-23 — added `ReadSideContext.eventContext`; removed `MessageConsumer` and its helpers
- 2026-12-23 — reviews applied; the full build passes at `2.0.0-SNAPSHOT.1100`
