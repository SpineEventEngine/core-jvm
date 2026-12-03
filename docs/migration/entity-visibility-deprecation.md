# Entity visibility is deprecated

This guide tells you what changes when you upgrade to `2.0.0-SNAPSHOT.870`, which uses Base
`2.0.0-SNAPSHOT.470`. The `(entity).visibility` option is deprecated. An entity state is now
either internal, as its options say, or open to everyone. Mark a state as internal with
`(internal_type)`. Start with section 1: aggregates, process managers, and entities that declare
no visibility become visible to client applications and to other Bounded Contexts.

## What changed

One option controlled two audiences: client applications, and the receptors of the application
itself. The states of aggregates, process managers, and plain entities were `NONE` by default,
and were hidden even from the Bounded Context that serves them. A projection could not subscribe
to an aggregate of its own context, and a process manager could not query it, unless
the aggregate was opened to the clients too.

Now the options of a state decide whether it stays inside its Bounded Context. An internal state
is open to the receptors and entities of the context that serves it, and closed to everyone else.
The docs of `(internal_type)` in `spine/options.proto` give the rules, in order of precedence.

## At a glance

| Area | Before | After |
|------|--------|-------|
| How to keep a state inside its Bounded Context | `visibility: NONE`, or no visibility for aggregates, process managers, and entities | `option (internal_type) = true;` |
| Default for aggregates, process managers, and entities | `NONE` | **not internal** |
| Default for projections | `FULL` | not internal |
| `(entity).visibility` | five levels | deprecated, see section 2 |
| An entity state in a file with `(internal_all)` | followed its visibility | internal, see section 3 |
| `@Internal` on a message class | made the type internal | ignored at runtime, see section 4 |
| A subscriber to an internal state in the context that serves it | `InsufficientVisibilityError` when its class is first used | allowed |
| A subscriber to an internal state in another context | `InsufficientVisibilityError` when its class is first used | `InsufficientVisibilityError` when its Bounded Context is built |
| `select()` of an internal state of the own context | refused | allowed |
| `EntityStateChanged` for an internal state | not posted | posted, see section 7 |
| `Repository.eventFilter()` | dropped `EntityStateChanged` for `NONE` by default | removed, see section 8 |

## 1. Mark the states you keep hidden with `(internal_type)`

An entity state that declares no visibility was hidden unless it was a projection. Now it is
open: client applications can subscribe to it and query it, and so can other Bounded Contexts.
To keep a state inside its Bounded Context, mark its type as internal:

```proto
message Order {
    option (entity).kind = AGGREGATE;
    option (internal_type) = true;

    OrderId id = 1;
}
```

Review every aggregate, process manager, and entity of your model that declares no visibility.

## 2. Replace the deprecated visibility

The deprecated values still compile and work, as follows:

| Declared | Treated as | Replace with |
|----------|------------|--------------|
| `NONE` | internal | `option (internal_type) = true;` |
| `SUBSCRIBE`, `QUERY`, `FULL` | not internal | nothing; in a file with `(internal_all)`, `option (internal_type) = false;` |
| `DEFAULT` | no effect | nothing |

So a state that declares `SUBSCRIBE` can now be queried, and a state that declares `QUERY` can
now be subscribed to. If a state declares both `(internal_type)` and a visibility,
`(internal_type)` wins. A build warning for the deprecated option is planned in
core-jvm-compiler ([#140](https://github.com/SpineEventEngine/core-jvm-compiler/issues/140)).

## 3. Check the entity states in files with `(internal_all)`

`option (internal_all) = true;` makes every type of the file internal, entity states included.
A state of such a file stays open only if it declares `(internal_type) = false`, or one of
the deprecated `SUBSCRIBE`, `QUERY`, and `FULL`. When you drop the deprecated value, declare
`(internal_type) = false` instead.

## 4. Mark the internal types instead of annotating them

Whether a type is internal now comes only from its Protobuf options: `(internal_type)`,
the deprecated `(entity).visibility`, and `(internal_all)`, in this order of precedence.
A message class annotated with `@Internal`, by hand or by a class pattern in the build, is no
longer internal at runtime. Mark its type with `(internal_type)`, or its file with
`(internal_all)`.

## 5. Subscribe to an internal state only in the context that serves it

If a receptor subscribes to an internal state of another Bounded Context, building the Bounded
Context of the receptor fails with `InsufficientVisibilityError`. The error names the state,
the receptor, and the context. Either stop marking the state as internal, or move the receptor
to the context that serves the entity.

Other Bounded Contexts do not receive the `EntityStateChanged` events of an internal state
either.

## 6. Query internal states with `select()`

A process manager queries the states of its own Bounded Context with `select()`, internal states
included. A query through the client API cannot target an internal state, whoever sends it.

## 7. Expect more `EntityStateChanged` events

`EntityStateChanged` is now posted for all entities, so that the receptors of
the serving context can follow internal states. With the new default, aggregates, process
managers, and entities that declared no visibility post it too. If your System contexts store
their events, expect the event store to grow accordingly.

## 8. Other API changes

- `BoundedContext.stateTypes(Visibility)` is removed. `stateTypes()` returns the state types of
  all the entities of the context.
- `EntityClass.visibility()` is removed.
- The `io.spine.server.entity.EventFilter` interface is removed, together with
  `Repository.eventFilter()` and the implementations `EventWhiteList`, `EventBlackList`,
  `EventFieldFilter`, and `CompositeEventFilter`. A repository now posts every event its
  entities emit, as well as every system event about them.
  - To keep some domain events off the `EventBus`, emit only the events you want posted, or add
    a `BusFilter` with `BoundedContextBuilder.addEventFilter()`. A `BusFilter` sees every event
    posted to the `EventBus` of the context, not only the events of one repository, and it can
    only accept or reject an event.
  - If you trimmed event fields with `EventFieldFilter`, emit a narrower event instead.
  - System events have no such filter: each receiver takes only the events it needs.
  - The filters of event queries and subscriptions, `io.spine.server.event.EventFilter` and
    `io.spine.client.EventFilter`, do not change.
- `io.spine.server.entity.FieldMasks` is removed: `EventFieldFilter` was its last user in
  the framework. To keep only the fields of a mask, call Protobuf's `FieldMaskUtil.merge()` with
  a new builder of the message type, and build the result with `buildPartial()`.
  `FieldMasks.applyMask()` returned the message unchanged for an empty mask, while `merge()` with
  an empty mask copies no fields, so check for an empty mask first if your code relied on that.
