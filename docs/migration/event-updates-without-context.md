# Client applications get events without their contexts

This guide tells you what changes when you upgrade to `2.0.0-SNAPSHOT.1100`. Upgrade the servers
together with their clients. Change the client code that reads `EventContext` in a consumer of
events, passes a `Consumer` variable to `observe()`, or uses an API that
[the table below](#at-a-glance) lists as removed. Check the read-side filters that handle
the context of an event.

## What changed, in one paragraph

A subscription to an event type gave the client each event with its context. The context has data
that a client should not get: the stack trace of a rejection, the rejected command, the chain of
the messages that led to the event, and the details of the user who started it. Now the client gets
only the event message. Receptors accept `EventContext` as before, and events are stored with their
contexts. On the server side, only the read-side filters see a difference: see
[Section 5](#5-read-the-context-of-an-event-in-a-read-side-filter).

## At a glance

| Area | Before | After |
|------|--------|-------|
| `EventUpdates` | `repeated spine.core.Event event = 1` | `repeated google.protobuf.Any message = 2` |
| `EventConsumer` | `(event, context)` | `(event)` |
| `SubscribedEventConsumer` | `(event, context, subscription)` | `(event, subscription)` |
| `observe()` for events | accepts a `Consumer` or an `EventConsumer` | accepts an `EventConsumer` |
| `observe()` for entity states | accepts a `Consumer` | accepts a `StateConsumer` |
| `CommandRequest.observeState()` in Java | the name of `observe()` for entity states | removed: use `observe()` |
| `EventConsumer.from()`, `StateConsumer.from()` | public | removed: use `consumer::accept` |
| `ConsumerErrorHandler` | gets a `MessageConsumer` | gets a `Consumer` |
| `MessageConsumer`, `EmptyContext` | public | removed |
| `SubscribingRequest` | four type parameters | two: the type of messages, and the type of the request; `observe()` is declared only in the classes that extend it |
| `SubscriptionUpdate.event(int)` and `events()` | public | removed: use `eventMessages()` |
| Filtering events by the fields of `EventContext` | supported | unchanged |
| `ReadSideContext.eventContext` | — | the context of the event that a subscriber is about to get |
| A read-side filter of `EventContext` that handles nested messages | gets the context of an event in a subscription | not called for it: use `ReadSideContext.eventContext` |

## 1. Upgrade the servers together with the clients

The field with the events has a new number and a new type. A client and a server of different
versions do not fail, but the client gets no events.

Recompile the client code, and the libraries that call `CommandRequest.observe()`. In the compiled
code, `observe(Class, Consumer)` was the method for events, and now it is the method for entity
states. So code that is not recompiled may call the wrong method.

## 2. Update the consumers

A consumer of events no longer gets the context.

In Java:

```java
// Before:
.observe(TaskAssigned.class, (event, context) -> show(event))
.observe(TaskAssigned.class, (event, context, subscription) -> { … })

// After:
.observe(TaskAssigned.class, event -> show(event))
.observe(TaskAssigned.class, (event, subscription) -> { … })
```

In Kotlin:

```kotlin
// Before:
observe<TaskAssigned> { event, _ -> show(event) }
observe<TaskAssigned> { event, _, subscription -> … }

// After:
observe<TaskAssigned> { event -> show(event) }
observe<TaskAssigned> { event, subscription -> … }
```

Check every lambda with two parameters, even if it compiles. Its second parameter is now
the subscription, not the context.

If you pass a method reference, remove the parameter of the context from the method.

If you pass a variable of the type `Consumer`, convert it. This applies to the consumers of events
and of entity states:

```java
Consumer<TaskAssigned> consumer = …

// Before:
.observe(TaskAssigned.class, consumer)

// After:
.observe(TaskAssigned.class, consumer::accept)
```

In Java, rename `observeState()` of a `CommandRequest` to `observe()`:

```java
// Before:
.observeState(Task.class, t -> t.byId(taskId).observe(this::render))

// After:
.observe(Task.class, t -> t.byId(taskId).observe(this::render))
```

If a handler of consuming errors names the type of its first parameter, replace `MessageConsumer`
with `java.util.function.Consumer`. The handler gets the consumer that you added, not a wrapper
around it. A consumer that accepts the subscription is an exception: the handler still gets
a wrapper, whose `toString()` is that of your consumer.

If you add the same instance of `StateConsumer` to a target twice, it now gets each state once, as
an `EventConsumer` does with events. Two `consumer::accept` references are two instances.

## 3. State in the event what the client needs to know

If a consumer read the time or the user from the context, add a field to the event message, and fill
it on the server. For example, if a task is assigned by someone at a certain time, and this matters
to the users, the event should say so:

```protobuf
message TaskAssigned {
    TaskId task = 1;
    UserId assignee = 2;
    UserId assigned_by = 3;
    google.protobuf.Timestamp when_assigned = 4;
}
```

The timestamp of the context is not a replacement for such a field. It tells when the framework
created the event, which may differ from the time that the domain means.

## 4. Keep the filters by the context

The server still applies the filters of a subscription to the whole event, so this code works as
before:

```java
var subscription = client.onBehalfOf(user)
        .subscribeToEvent(TaskAssigned.class)
        .where(eq(EventContext.Field.pastMessage().actorContext().actor(), userId))
        .observe(event -> show(event))
        .post();
```

The consumers added to a `CommandRequest` also get only the events that originate from its command,
as before.

## 5. Read the context of an event in a read-side filter

A filter of an event message can now use the context of the event. For example, it can show an event
only to the user who caused it:

```kotlin
class OwnEventsOnly : ReadSideFilter<TaskAssigned>() {

    override fun filter(message: TaskAssigned, context: ReadSideContext): TaskAssigned? {
        val causedBy = context.eventContext?.actorContext()?.actor
        return if (causedBy == context.actorContext.actor) message else null
    }
}
```

The property is `null` if the filter handles the state of an entity or the response of
an Application Query. In a class that implements `ReadSideContext`, such as a test stub, add
the new property.

The context is no longer filtered as a message. A `ReadSideFilter` created with `nested` set to
`true` got the context of an event, and the messages in this context, such as the rejected command.
If a filter of yours removed this data from the events of a subscription, you no longer need it for
this purpose, because the client does not get the context.
