---
slug: third-party-context-publisher
branch: claude/third-party-publisher-1755
owner: claude
status: in-progress
started: 2026-11-30
---

## Goal

A `ThirdPartyContext` becomes a light event publisher that the `Application` keeps apart from
its Bounded Contexts. Issue #1755. Built on PR #1754 (`.830`), which was merged into `master`
with a merge commit whose second parent is the base of this branch, so the PR targets `master`
with no merge.

## Context

- `emittedEvent()` checks the tenancy, creates the event with `EventFactory.forImport()`, and
  publishes it with the `IntegrationBroker` of the context it builds. Nothing else of that
  context is used: a domain context and a System context, each with buses, a `Stand`, a broker,
  an `EventStore`, `CatchUpRepository`, and `ShardMaintenanceRepository`.
- `EventsExchange.publish()` publishes on the channel of the event type unconditionally (it skips
  only external events). The broker's status and configuration exchanges serve the events that
  a context posts to its own `EventBus`; a third-party context never posts there.
- `Application.contexts()` lists the third-party context, so the services keep subscriptions
  in it, fit topics to its tenancy, and may record refusals in it.
- `AbstractChannelObserver.onNext()` skips a message whose origin is the receiver's own context,
  or the System context of it, or whose receiver is the System context of the origin.
- Production code never calls `TenantIndex.keep()` (since #1709): tenants are registered by
  the application, so emitting needs nothing from the tenant index.

## Decisions

1. **Publisher.** A new internal Kotlin class `ThirdPartyPublisher` in
   `io.spine.server.integration`: a `PublisherHub` over the transport of the `ServerEnvironment`,
   and the name of the third-party context as the origin of the external messages. It publishes
   each event on the channel of its type, as `EventsExchange` does. No status or configuration
   exchange: nobody needs to ask a third-party context for its events.
2. **`ThirdPartyContext`.** Keeps its public API. The `Application` gives it a publisher when it
   is built (`attach(TransportFactory)`); it builds no `BoundedContext`. It checks the tenancy
   with its own name and tenancy, as before.
3. **`Application`.** Keeps the third-party contexts in a list of their own. `contexts()` and
   `toString()` show the Bounded Contexts only. `close()` closes the third-party contexts first,
   then the Bounded Contexts, the tenant index, and the environment.
4. **At least one Bounded Context.** An application of third-party contexts alone is now refused:
   the services assume that an application has a context (`ServiceDelegate.refuseMisfit()`).
   Flagged in the PR and the migration note.
5. **Names.** A third-party name must not repeat a name, or a System name, of another context,
   and reserves its own System name: a context named `<name>_System` would never get the events
   of the third-party context `<name>`, as the channel observers skip them.

## Steps

- [x] `ThirdPartyPublisher`; `ThirdPartyContext` attaches to the transport; KDoc.
- [x] `Application`: the third-party list, `contexts()`, closing, at least one context, names.
- [x] Tests: `ApplicationSpec`, `ThirdPartyContextSpec`, `DuplicateContextNameSpec`, a spec of
      what the third-party context builds and publishes, the tenancy fit of subscriptions.
- [x] Migration note `docs/migration/third-party-context-as-publisher.md`.
- [ ] `./config/pull`, version bump, `./gradlew build`, `/pre-pr`, PR.

## Notes

- Version `.840`: breaking, as an application of third-party contexts alone is now refused,
  and `Application.contexts()` returns fewer contexts.
- Focused run (`ApplicationSpec`, `ThirdParty*`, `DuplicateContextNameSpec`,
  `BoundedContextBuilderSpec`, `StateUpdatesOfEveryContextSpec`, `IntegrationBrokerTest`,
  `SubscriptionService*`): 193 tests, all green.
- `./config/pull` rolled `Base` back from `.466` to `.465`; restored, so nothing to commit.
- The owner: never say a third-party context "has no model"; name what it lacks.
- Kotlin review: `ThirdPartyPublisher` guards publishing (read) and closing (write) with
  a `ReentrantReadWriteLock`, so closing waits for the events being published and no channel
  is opened on a closed hub (`ThirdPartyPublisherSpec`). Not taken: rolling back built contexts
  when attaching a third-party context fails; that race existed before, and needs a detach.
