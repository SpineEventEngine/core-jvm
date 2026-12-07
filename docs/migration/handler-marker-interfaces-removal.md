# Marker interfaces of handlers are removed

This guide tells you what changes when you upgrade to `2.0.0-SNAPSHOT.890`. Four interfaces
that marked the classes handling messages are removed. Classes derived from `AbstractSubscriber`,
`AbstractEventReactor`, `AbstractCommander`, or `AbstractAssignee` need no changes, unless they
call `doNothing()`. The same goes for aggregates, process managers, and projections.

## What changed, in one paragraph

Each removed interface named a kind of handler, and only combined other marker interfaces.
These stay, and say what a class does with messages: `EventReceiver` and `CommandReceiver` for
the messages it receives, `EventProducer` and the new `CommandProducer` for the messages it
produces. The handler base classes, aggregates, process managers, and projections implement them
directly. The removed interfaces declared no members of their own, apart from
`Commander.doNothing()`. A Bounded Context does not register a class by them, nor does the
server look for them when it finds the methods that handle messages.

## At a glance

| Interface | Was implemented by | Use instead |
|-----------|--------------------|-------------|
| `io.spine.server.event.EventSubscriber` | `AbstractSubscriber`, `Projection` | `io.spine.server.event.EventReceiver` |
| `io.spine.server.event.EventReactor` | `AbstractEventReactor`, `Aggregate`, `ProcessManager` | `EventReceiver` and `io.spine.server.EventProducer` |
| `io.spine.server.command.Commander` | `AbstractCommander`, `ProcessManager` | `io.spine.server.command.CommandReceiver` and `EventReceiver` |
| `io.spine.server.command.Assignee` | `AbstractAssignee`, `Aggregate`, `ProcessManager` | `CommandReceiver` |
| `Commander.doNothing()` | `AbstractCommander`, `ProcessManager` | `DoNothing.getDefaultInstance()` |

The last column names the interfaces that the removed one extended. The classes in the second
column implement them now. A `CommandReceiver` is an `EventProducer`, as it may reject
commands. `AbstractCommander` and `ProcessManager` also implement the new
`io.spine.server.command.CommandProducer`, as their `@Command` methods produce commands.

## 1. Classes that implement an interface directly

Implement what the last column of the table names in place of the removed interface.
The class keeps the same members, apart from `doNothing()`, because the removed interfaces
added none of their own.

```java
// Before.
final class AuditTrail implements EventDispatcher, EventReactor { ... }

// After.
final class AuditTrail implements EventReceiver, EventProducer, EventDispatcher { ... }
```

## 2. Variables, parameters, and bounds of these types

Declare them with the base class of the handlers you keep there, for example `AbstractCommander`
in place of `Commander`. Where they held handlers of several kinds, use the interface all of
them implement: `EventReceiver` for handlers that receive events, `CommandReceiver` for those
that receive commands, or `EventProducer` for those that produce events or rejections.

## 3. `doNothing()`

A commander or a process manager that returns `DoNothing` from a `@Command` method now
creates the `DoNothing` message itself:

```java
// Before.
return EitherOf3.withC(doNothing());

// After.
return EitherOf3.withC(DoNothing.getDefaultInstance());
```
