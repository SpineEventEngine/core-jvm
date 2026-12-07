# Marker interfaces of handlers are removed

This guide tells you what changes when you upgrade to `2.0.0-SNAPSHOT.890`. Seven interfaces
that marked the classes handling messages are removed. Classes derived from the base classes of
handlers need no changes, unless they call `doNothing()`. The same goes for aggregates,
process managers, and projections.

## What changed, in one paragraph

The interfaces declared no members of their own, apart from `Commander.doNothing()`. A Bounded
Context does not register a class by them: it takes dispatchers and repositories. Nor does the
server look for them when it finds the methods that handle messages. The methods that build
events or rejections need their class to be an `EventProducer`, and `EventProducer` stays.

## At a glance

| Interface | Was implemented by | Use instead |
|-----------|--------------------|-------------|
| `io.spine.server.event.EventSubscriber` | `AbstractSubscriber`, `Projection` | nothing |
| `io.spine.server.event.EventReceiver` | the classes of `EventSubscriber`, `EventReactor`, and `Commander` | nothing |
| `io.spine.server.event.EventReactor` | `AbstractEventReactor`, `Aggregate`, `ProcessManager` | `io.spine.server.EventProducer` |
| `io.spine.server.event.Whenever` | `Reaction`, `Policy` | nothing |
| `io.spine.server.command.Commander` | `AbstractCommander`, `ProcessManager` | `io.spine.server.EventProducer` |
| `io.spine.server.command.CommandReceiver` | the classes of `Commander` and `Assignee` | `io.spine.server.EventProducer` |
| `io.spine.server.command.Assignee` | `AbstractAssignee`, `Aggregate`, `ProcessManager` | `io.spine.server.EventProducer` |
| `Commander.doNothing()` | | `DoNothing.getDefaultInstance()` |

`EventReactor`, `Commander`, `CommandReceiver`, and `Assignee` extended `EventProducer`.

## 1. Classes that implement an interface directly

Implement `EventProducer` in place of `EventReactor`, `Commander`, `CommandReceiver`, or
`Assignee`. The class keeps the same members, because these interfaces added none to
`EventProducer`. Remove `EventSubscriber`, `EventReceiver`, and `Whenever` with nothing in
their place.

```java
// Before.
final class AuditTrail implements EventDispatcher, EventReactor { ... }

// After.
final class AuditTrail implements EventDispatcher, EventProducer { ... }
```

## 2. Variables, parameters, and bounds typed with one

Type them with the base class of the handlers you keep there, for example `AbstractCommander`
in place of `Commander`. Where they held handlers of several kinds, such as aggregates and
standalone assignees, use `EventProducer`, or `Object` if subscribers are among them.

## 3. `doNothing()`

A commander or a process manager that returns `DoNothing` from a `@Command` method creates
the message by itself:

```java
// Before.
return EitherOf3.withC(doNothing());

// After.
return EitherOf3.withC(DoNothing.getDefaultInstance());
```
