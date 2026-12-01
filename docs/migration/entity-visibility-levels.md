# Two levels of entity visibility

This guide tells you what changes when you upgrade to `2.0.0-SNAPSHOT.870`, which uses Base
`2.0.0-SNAPSHOT.470`. The `(entity).visibility` option now has two levels, `PUBLIC` and
`INTERNAL`, and `PUBLIC` is the default for every kind of entity. Check section 1 first:
aggregates, process managers, and entities that declare no visibility become visible to
client applications and to other Bounded Contexts.

## What changed, in one paragraph

One option controlled two audiences: client applications, and the receptors of the application
itself. `NONE`, the default for aggregates, process managers, and plain entities, kept their
states even from the Bounded Context that serves them. A projection could not subscribe to
an aggregate of its own context, and a process manager could not query it, unless the aggregate
was opened to the clients too. Now the levels govern only what leaves the Bounded Context.
Its own receptors subscribe to its states, and its entities query them, at any level. See
the docs of `EntityOption.Visibility` in `spine/options.proto` for the meaning of each level.

## At a glance

| Area | Before | After |
|------|--------|-------|
| Levels | `NONE`, `SUBSCRIBE`, `QUERY`, `FULL`; `DEFAULT` for none declared | `PUBLIC`, `INTERNAL` |
| Default for aggregates, process managers, and entities | `NONE` | **`PUBLIC`** |
| Default for projections | `FULL` | `PUBLIC` |
| `DEFAULT`, `NONE`, `SUBSCRIBE`, `QUERY`, `FULL` | levels | deprecated, see section 2 |
| A subscriber to a hidden state in the context that serves it | `InsufficientVisibilityError` when its class is first used | allowed |
| A subscriber to a hidden state in another context | `InsufficientVisibilityError` when its class is first used | `InsufficientVisibilityError` when its context is built |
| `select()` of a hidden state of the own context | refused | allowed |
| `EntityStateChanged` for a hidden state | not posted | posted, see section 5 |
| `Repository.eventFilter()` by default | dropped `EntityStateChanged` for `NONE` | allows all events |

## 1. Mark the states you keep hidden as `INTERNAL`

An entity state that declares no visibility was hidden unless it was a projection. Now it is
`PUBLIC`. Client applications can subscribe to it and query it, and so can other Bounded
Contexts. To keep a state inside its Bounded Context, declare it `INTERNAL`:

```proto
message Order {
    option (entity) = { kind: AGGREGATE visibility: INTERNAL };

    OrderId id = 1;
}
```

Review every aggregate, process manager, and entity of your model that declares no visibility.

## 2. Replace the deprecated values

The old values still compile and work, as follows:

| Declared | Treated as |
|----------|------------|
| `DEFAULT` | `PUBLIC` (an alias) |
| `NONE` | `INTERNAL` |
| `SUBSCRIBE` | `PUBLIC` |
| `QUERY` | `PUBLIC` |
| `FULL` | `PUBLIC` |

So a state that declares `SUBSCRIBE` can now be queried, and a state that declares `QUERY` can
now be subscribed to. Replace the values with `PUBLIC` or `INTERNAL`. A build warning for
the deprecated values is planned in core-jvm-compiler
([#140](https://github.com/SpineEventEngine/core-jvm-compiler/issues/140)).

Java code that switches over `Visibility` can no longer use `case DEFAULT:`, since `DEFAULT` is
an alias of `PUBLIC` now. Kotlin code with an exhaustive `when` over `Visibility` needs
a branch for `INTERNAL`.

## 3. Subscribe to an `INTERNAL` state only in the context that serves it

A receptor that subscribes to an `INTERNAL` state of another Bounded Context fails the build of
its context with `InsufficientVisibilityError`. The error names the state, the receptor, and
the context. Either make the state `PUBLIC`, or move the receptor to the context that serves
the entity.

The Bounded Context that serves an `INTERNAL` state never publishes its updates to other
contexts, including to the receptors that take `EntityStateChanged` events as such.

## 4. Query `INTERNAL` states with `select()`

A process manager queries the states of its own Bounded Context with `select()`, `INTERNAL`
states included. A query through the client API reads only `PUBLIC` states, whoever sends it,
including another Bounded Context.

## 5. Expect more `EntityStateChanged` events

`EntityStateChanged` is now posted for the entities of both levels, so that the receptors of
the serving context can follow `INTERNAL` states. With the new default, aggregates, process
managers, and entities that declared no visibility post it too. If your System contexts store
their events, expect the event store to grow accordingly.

## 6. Other API changes

- `BoundedContext.stateTypes(Visibility)` counts a deprecated level as the level it is
  treated as. For example, `stateTypes(FULL)` returns the same types as `stateTypes(PUBLIC)`.
- `Repository.eventFilter()` allows all events by default. A repository that overrode it to
  keep `EntityStateChanged` needs no change.
