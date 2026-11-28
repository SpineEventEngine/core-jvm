# Receptors take events from every Bounded Context

This guide tells you what changes when you upgrade to `2.0.0-SNAPSHOT.830`. A receptor now takes
the events of its type no matter which Bounded Context posts them, and the `@External` annotation
has no effect. Most code needs no changes. Code that reads the removed model API stops compiling,
and needs the changes below. Check the receptors that should see only their own context before
you deploy; see [Before you deploy](#before-you-deploy).

## What changed, in one paragraph

`@External` on the event parameter of a receptor told the framework that the receptor wanted
the events of other Bounded Contexts. A context asked the integration broker only for the event
types of such receptors, and an event went only to the receptors of its origin. A receptor
without the annotation never got the events of other contexts, and nothing reported it. Yet
the type of an event cannot tell where the event comes from: several contexts may post one
event type, a third-party context may emit it, and a receptor may return `Iterable<EventMessage>`.
So a receptor now takes the events of its type from its own context and from every other context,
and a context asks the broker for every event type that its receptors take. A receptor gets
each event once, however many contexts post the type. A subscription to an entity state is the
exception: it takes the updates of the state from the one context that serves the entity, which
the framework works out from the `@BoundedContext` annotations, as before.

## At a glance

| Area | Before | After |
|------|--------|-------|
| A receptor without `@External` | takes the events of its own context | takes the events of every context |
| A receptor with `@External` | takes the events of other contexts | takes the events of every context |
| `@External` | marks a receptor of the events of other contexts | **deprecated**, has no effect |
| `@AcceptsExternal` | marks `@Subscribe`, `@React`, and `@Command` | **deprecated**, removed from them |
| A subscription to an entity state | its origin comes from `@BoundedContext`; `@External` must agree | its origin comes from `@BoundedContext` |
| The events that a context publishes through the broker | the wanted types that the context does not take itself | every posted event of a wanted type |
| A System context | asks the broker for nothing, as none of its receptors is external | asks the broker for nothing, by design |
| `SignalOriginMismatchError`, `ExternalCommandReceiverMethodError` | thrown when the origin does not match `@External` | **removed** |
| `Attribute`, `Receptor.attributes()`, `Receptor.discoverAttributes()`, `AbstractReceptor.attributeSuppliers()` | public | **removed** |
| `Receptor.isExternal()`, `isDomestic()`, `ensureExternalMatch()` | public | **removed**; `StateSubscriberMethod.isExternal()` stays |
| `domesticEvents()` and `externalEvents()` of `EventReceiverClass`, `AggregateClass`, `ProcessManagerClass`, `EventReactorClass`, `CommanderClass` | the events of the receptors of each origin | **removed**; use `events()` |
| `domesticEvents()` and `externalEvents()` of `EventSubscriberClass` and `ProjectionClass` | the events of the receptors of each origin | all the events, except the updates of entity states |
| `domesticEventClasses()` and `externalEventClasses()` of `EventDispatcher` | abstract | default to all the event classes of the dispatcher |

## 1. Remove `@External`

The annotation still compiles, with a deprecation warning, and does nothing. Remove it:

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

## 2. Watch only your own context where you need to

A receptor of an event type that other contexts post too now gets their events. For example,
a subscriber that logs System events, such as `HandlerFailedUnexpectedly`, in each context now
logs the events of the System contexts of all the contexts. If a dispatcher must see only
the events of its own context, make it take no events from other contexts. Event subscribers,
event reactors, the repositories of aggregates and process managers, and dispatchers of your
own can do it:

```kotlin
internal class FailureLog : AbstractEventSubscriber() {

    override fun externalEventClasses(): ImmutableSet<EventClass> = EventClass.emptySet()

    @Subscribe
    internal fun on(event: HandlerFailedUnexpectedly) { … }
}
```

A projection or a commander always takes the events of every context. If it must follow only
the events of its own context, give those events a type of their own, which other contexts do
not post.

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

## 4. Stop reading the removed model API

The origin of a receptor is no longer an attribute of its method. Replace the calls:

- `receptor.isExternal()` of a state subscriber: `((StateSubscriberMethod) receptor).isExternal()`.
- `receptor.isExternal()` of any other receptor: no replacement; it takes events of every origin.
- `receptor.attributes()`: no replacement; `@External` was the only attribute.
- `domesticEvents()` or `externalEvents()` of a model class of aggregates, process managers,
  event reactors, or commanders: `events()`.
- A `catch` of `SignalOriginMismatchError` or `ExternalCommandReceiverMethodError`: remove it;
  nothing throws them.

## Before you deploy

1. **Upgrade all the servers of an application together.** The broker now asks other contexts
   for more event types, and a context publishes the events of a type that it takes too.
2. **Check the receptors of shared event types.** Find the event types that more than one
   context posts, including the System events and the events of third-party contexts. Their
   receptors now get the events of every context. Change the receptors that must not get them,
   as shown in [section 2](#2-watch-only-your-own-context-where-you-need-to).
3. **Expect more traffic through the broker.** A context now asks for every event type that its
   receptors take. Other contexts publish only the events they actually post, so the traffic
   grows wherever one context posts an event type that the receptors of another context take
   without `@External`.
