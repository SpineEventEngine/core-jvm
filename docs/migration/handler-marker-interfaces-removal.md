# Marker interfaces of handlers are removed

This guide tells you what changes when you upgrade to `2.0.0-SNAPSHOT.890`. Five interfaces
that marked the classes handling messages are removed. Classes derived from `AbstractSubscriber`,
`AbstractEventReactor`, `AbstractCommander`, or `AbstractAssignee` need no changes, unless they
call `doNothing()`. The same goes for aggregates, process managers, and projections.

## What changed, in one paragraph

The interfaces declared no members of their own, apart from `Commander.doNothing()`. A Bounded
Context does not register a class by them: it takes dispatchers and repositories. Nor does the
server look for them when it finds the methods that handle messages. What these methods need
from their class is one of the two interfaces that stay. The methods that build events or
rejections need an `EventProducer`. Subscribers, and commanders that react to events, need
an `EventReceiver`. So aggregates and event reactors, whose methods build events, are no longer
`EventReceiver`s.

## At a glance

| Interface | Was implemented by | Use instead |
|-----------|--------------------|-------------|
| `io.spine.server.event.EventSubscriber` | `AbstractSubscriber`, `Projection` | `io.spine.server.event.EventReceiver` |
| `io.spine.server.event.EventReactor` | `AbstractEventReactor`, `Aggregate`, `ProcessManager` | `io.spine.server.EventProducer` |
| `io.spine.server.command.Commander` | `AbstractCommander`, `ProcessManager` | `EventReceiver` and `EventProducer` |
| `io.spine.server.command.CommandReceiver` | the classes of `Commander` and `Assignee` | `EventProducer` |
| `io.spine.server.command.Assignee` | `AbstractAssignee`, `Aggregate`, `ProcessManager` | `EventProducer` |
| `Commander.doNothing()` | `AbstractCommander`, `ProcessManager` | `DoNothing.getDefaultInstance()` |

For each interface, the last column names what the methods of its classes need, and the classes
in the second column implement that.

`Aggregate`, `AbstractEventReactor`, and `Reaction` were `EventReceiver`s through `EventReactor`.
They no longer are, as their methods need only an `EventProducer`. For the same reason,
`io.spine.server.event.Whenever`, which `Reaction` and `Policy` implement, stays but no longer
extends `EventReceiver`. Process managers, commanders, `Policy`, subscribers, and projections
still are `EventReceiver`s.

## 1. Classes that implement an interface directly

Implement what the last column of the table names in place of the removed interface.
The class keeps the same members, apart from `doNothing()`, because the removed interfaces
added none of their own.

```java
// Before.
final class AuditTrail implements EventDispatcher, EventReactor { ... }

// After.
final class AuditTrail implements EventDispatcher, EventProducer { ... }
```

## 2. Variables, parameters, and bounds of these types

Declare them with the base class of the handlers you keep there, for example `AbstractCommander`
in place of `Commander`. Where they held handlers of several kinds, use `EventProducer` for
handlers whose methods build events or rejections, and `EventReceiver` for subscribers,
projections, commanders, and process managers.

Code that treats an aggregate, an event reactor, or a `Reaction` as an `EventReceiver` no longer
compiles. Use `EventProducer` or the base class there instead.

## 3. `doNothing()`

A commander or a process manager that returns `DoNothing` from a `@Command` method now
creates the `DoNothing` message itself:

```java
// Before.
return EitherOf3.withC(doNothing());

// After.
return EitherOf3.withC(DoNothing.getDefaultInstance());
```
