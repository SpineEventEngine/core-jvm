# Third-party contexts as publishers of events

This guide tells you what changes when you upgrade to `2.0.0-SNAPSHOT.840`. A `ThirdPartyContext`
no longer builds a Bounded Context: it publishes the events it emits through the transport of
its application. Its API does not change, and most code needs no changes. Check the sections below
if your code reads `Application.contexts()`, or builds an application of third-party contexts
alone.

## What changed, in one paragraph

A `ThirdPartyContext` only publishes events, yet it built a whole Bounded Context to do so:
buses, a `Stand`, an event store, and a System context with repositories of its own. The
application listed it among its Bounded Contexts, so the client services treated it as one.
A subscription to an event type could be kept in it, where no event ever arrived. A topic could
pass the tenancy check against the third-party context, although no Bounded Context of
the application could serve the topic. And its System context could record a request that
the services refused. Now the application gives each third-party context a publisher connected
to the transport of its `ServerEnvironment`, and keeps the third-party contexts apart from its
Bounded Contexts.

## At a glance

| Area | Before | After |
|------|--------|-------|
| `ThirdPartyContext.singleTenant()`, `multiTenant()`, `emittedEvent()`, `close()`, `isOpen()` | public | unchanged |
| `Application.Builder.add(ThirdPartyContext)` | public | unchanged |
| What a third-party context creates | a Bounded Context with its System context, their buses, and their storages | a publisher on the transport |
| `Application.contexts()` and `Application.toString()` | include the third-party contexts | the Bounded Contexts only |
| An application of third-party contexts alone | built | **refused** with `IllegalStateException` |
| A topic that fits only the tenancy of a third-party context | accepted, but its subscription never got an update | refused with `TENANT_ERROR` |
| Closing the application | closed the third-party contexts with the others | closes the third-party contexts first |
| The name of a third-party context | must differ from the names of the other contexts and of their System contexts | unchanged |

## 1. Keep the third-party contexts you add

A third-party context is no longer in `Application.contexts()`. Code that looked for it there, or
counted the contexts of the application, should keep a reference to the `ThirdPartyContext` it
adds to the builder instead:

```kotlin
val calendar = ThirdPartyContext.singleTenant("Calendar")
val application = application {
    serverEnvironment = environment
    add(singleTenantContext("Scheduling") { add(MeetingRepository()) })
    add(calendar)
}
application.contexts() // `Scheduling` only.
calendar.emittedEvent(event, actor)
```

## 2. Give each application a Bounded Context

An application now needs at least one Bounded Context besides its third-party contexts. If
an application had only third-party contexts, for example in a process that emits the events
of an external system into the contexts of other processes, add a Bounded Context to it.
In Kotlin:

```kotlin
val calendar = ThirdPartyContext.singleTenant("Calendar")
val application = application {
    serverEnvironment = environment
    add(singleTenantContext("CalendarGateway") {})
    add(calendar)
}
```

In Java:

```java
var calendar = ThirdPartyContext.singleTenant("Calendar");
var application = Application.newBuilder()
        .setServerEnvironment(environment)
        .add(BoundedContext.singleTenant("CalendarGateway"))
        .add(calendar)
        .build();
```

## Before you deploy

1. **Upgrade the servers.** The clients and the protocol do not change. A third-party context
   publishes its events on the same channels as before, so the receiving contexts get them as
   they did.
2. **Check the topics that only a third-party context fitted.** In an application of
   single-tenant Bounded Contexts with a multi-tenant third-party context, a topic with a tenant
   is now refused with `TENANT_ERROR`. So is a topic without a tenant in an application of
   multi-tenant Bounded Contexts with a single-tenant third-party context. Such topics never got
   any events.
3. **Expect fewer resources in use.** A third-party context now creates no storages, registers
   no inboxes with the `Delivery`, and does not announce itself to the other contexts on
   the transport.
