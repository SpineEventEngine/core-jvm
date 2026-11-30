# Receptors take events from every Bounded Context

This guide tells you what changes when you upgrade to `2.0.0-SNAPSHOT.830`. A receptor now takes
the events of its type no matter which Bounded Context posts them, and a subscriber to an entity
state takes its updates from the context that serves the entity, whichever context it is.
The `@External` and `@BoundedContext` annotations have no effect. Most code needs no changes.
Code that reads the removed model API stops compiling, and needs the changes below. Check
the receptors that should see only their own context before you deploy; see
[Before you deploy](#before-you-deploy).

## What changed

`@External` on the event parameter of a receptor told the framework that the receptor wanted
the events of other Bounded Contexts. A context asked the integration broker only for the event
types of such receptors, and an event went only to the receptors of its origin. A receptor
without the annotation never got the events of other contexts, and nothing reported it. Yet
the type of an event cannot tell where the event comes from: several contexts may post one
event type, a third-party context may emit it, and a receptor may return `Iterable<EventMessage>`.
So a receptor now takes the events of its type from its own context and from every other context,
and a context asks the broker for every event type that its receptors take. A receptor gets
each event once, however many contexts post the type.

A subscription to an entity state also had an origin. The framework worked it out by comparing
the `@BoundedContext` annotations of the packages of the subscriber and of the state type, not
the contexts that the subscriber and the entity actually belong to. A missing or mismatching
annotation lost the updates without a word. Now a subscriber takes the updates of a state from
the one context that serves the entity, whichever context it is. A context asks the broker
for the updates of each state type that its subscribers take, and only the context that serves
the entity publishes them. Nothing reads `@BoundedContext` any more.

## At a glance

| Area | Before | After |
|------|--------|-------|
| A receptor without `@External` | takes the events of its own context | takes the events of every context |
| A receptor with `@External` | takes the events of other contexts | takes the events of every context |
| `@External` | marks a receptor of the events of other contexts | **deprecated**, has no effect |
| `@AcceptsExternal` | marks `@Subscribe`, `@React`, and `@Command` | **deprecated**, removed from them |
| A subscription to an entity state | its origin comes from `@BoundedContext`; `@External` must agree | takes the updates from the context that serves the entity; needs no annotation |
| `@BoundedContext` | names the context of a package; decides the origin of state subscriptions | **deprecated**, has no effect |
| The events that a context publishes through the broker | the wanted types that the context does not take itself | every posted event of a wanted type |
| The updates of entity states that a context gets through the broker | all the updates of every other context, once it subscribes to one state of another context | only the updates of the states that its receptors take |
| A System context | asks the broker for nothing, as none of its receptors is external | asks the broker for nothing, by design |
| `SignalOriginMismatchError`, `ExternalCommandReceiverMethodError` | thrown when the origin does not match `@External` | **removed** |
| `Attribute`, `Receptor.attributes()`, `Receptor.discoverAttributes()`, `AbstractReceptor.attributeSuppliers()` | public | **removed** |
| `Receptor.isExternal()`, `isDomestic()`, `ensureExternalMatch()`, `StateSubscriberMethod.isExternal()` | public | **removed** |
| `domesticEvents()` and `externalEvents()` of `EventReceiverClass`, `AggregateClass`, `ProcessManagerClass`, `EventReactorClass`, `CommanderClass` | the events of the receptors of each origin | **removed**; use `events()` |
| `domesticEvents()` and `externalEvents()` of `EventSubscriberClass` and `ProjectionClass` | the events of the receptors of each origin | **removed**; use `events()` |
| `domesticStates()` and `externalStates()` of `StateSubscribingClass` and `ProjectionClass` | the states of the subscribers of each origin | **removed**; use `states()`, which `EventSubscriberClass` has too |
| `domesticEventClasses()` and `externalEventClasses()` of `EventDispatcher` | abstract | **removed**; see `takesEventsOfOtherContexts()` |
| `EventDispatcher.takesEventsOfOtherContexts()` | — | **new**; `true` unless a dispatcher must see only its own context |
| `EventClass.emptySet()` | public | **removed**; use `ImmutableSet.of()` |
| `AbstractEventSubscriber` | the base class of event subscribers | **renamed** to `AbstractSubscriber`, the base of the subscribers to events and to entity states |
| `AsyncEventSubscriber` | the base class of asynchronous event subscribers | **renamed** to `AsyncSubscriber` |

## 1. Remove `@External` and `@BoundedContext`

The annotations still compile, with a deprecation warning, and do nothing. Remove `@External`:

```kotlin
// Before.
@Subscribe
internal fun on(@External event: UserDeleted) { … }

// After.
@Subscribe
internal fun on(event: UserDeleted) { … }
```

A subscription to the state of an entity of another context needs no annotation either:

```java
// Before.
@Subscribe
void on(@External Organization organization) { … }

// After.
@Subscribe
void on(Organization organization) { … }
```

Remove `@BoundedContext` from your `package-info.java` files, with its import. A Bounded Context
consists of what its builder adds to it, whatever the packages of the classes:

```java
// Before.
@BoundedContext("Organizations")
package com.example.organizations;

import io.spine.core.BoundedContext;

// After.
package com.example.organizations;
```

## 2. Watch only your own context where you need to

A receptor of an event type that other contexts post too now gets their events. For example,
a subscriber that logs System events, such as `HandlerFailedUnexpectedly`, in each context now
logs the events of the System contexts of all the contexts. If a dispatcher must see only
the events of its own context, make it take no events from other contexts. Event subscribers,
event reactors, the repositories of aggregates, process managers, and projections, and
dispatchers of your own can do it:

```kotlin
internal class FailureLog : AbstractSubscriber() {

    override fun takesEventsOfOtherContexts(): Boolean = false

    @Subscribe
    internal fun on(event: HandlerFailedUnexpectedly) { … }
}
```

Such a dispatcher also takes no updates of the entity states served by other contexts.
A commander always takes the events of every context. If it must follow only the events of its
own context, give those events a type of their own, which other contexts do not post.

## 3. Route the events of third-party contexts

A receptor now gets the events that a `ThirdPartyContext` emits, even when its own context posts
the event type too. Unless told otherwise, the repositories of aggregates and projections route
an event by its producer ID. The producer of an event of a third-party context is that context,
not an entity, so route such event types by a field of the event. The repositories of process
managers route an event by its first field; check that this field identifies the process for
the events of other contexts too.

```java
@Override
protected void setupEventRouting(EventRouting<DocumentId> routing) {
    super.setupEventRouting(routing);
    routing.route(DocumentImported.class,
                  (message, context) -> withId(message.getId()));
}
```

## 4. Update the renamed and removed API

`AbstractEventSubscriber` is now `AbstractSubscriber`, as it subscribes to entity states too, and
`AsyncEventSubscriber` is now `AsyncSubscriber`. Rename them in the `extends` clauses and imports
of your subscribers.

The origin of a receptor is no longer an attribute of its method. Replace the calls:

- `receptor.isExternal()`, of any receptor: no replacement. A receptor takes events of every
  origin, and a state subscriber takes the updates from the context that serves the entity.
- `receptor.attributes()`: no replacement; `@External` was the only attribute.
- `domesticEvents()` or `externalEvents()` of any model class: `events()`.
- `domesticStates()` or `externalStates()`: `states()`.
- `domesticEventClasses()` or `externalEventClasses()` of a dispatcher: `eventClasses()`.
  To see only your own context, override `takesEventsOfOtherContexts()`; see
  [section 2](#2-watch-only-your-own-context-where-you-need-to).
- A `catch` of `SignalOriginMismatchError` or `ExternalCommandReceiverMethodError`: remove it;
  nothing throws them.

## Before you deploy

1. **Upgrade all the servers of an application together.** The broker now asks other contexts
   for more event types, a context publishes the events of a type that it takes too, and
   the updates of entity states are asked for by the state type.
2. **Check the receptors of shared event types.** Find the event types that more than one
   context posts, including the System events and the events of third-party contexts. Their
   receptors now get the events of every context. Change the receptors that must not get them,
   as shown in [section 2](#2-watch-only-your-own-context-where-you-need-to).
3. **Expect different traffic through the broker.** A context now asks for every event type
   that its receptors take. Other contexts publish only the events they actually post, so
   the traffic grows wherever one context posts an event type that the receptors of another
   context take without `@External`. The updates of entity states shrink: a context gets only
   the updates of the states that its receptors take, not all the updates of every context.
