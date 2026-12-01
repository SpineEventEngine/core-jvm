---
slug: visibility-public-internal
branch: claude/visibility-enum-refactor-a0cc2c
owner: claude
status: in-progress
started: 2026-12-01
---

## Goal

Replace the five levels of `(entity).visibility` with two, `PUBLIC` and `INTERNAL`, so that
receptors of the serving Bounded Context can read any entity state, while other contexts and
clients read only `PUBLIC` ones. Issue #1758. Closes core-jvm-compiler#137 as not planned.

## Context

- The `Visibility` enum lives in `base-libraries`, `base/src/main/proto/spine/options.proto`
  (`EntityOption.Visibility`). core-jvm reads it through `EntityVisibility` (`@Internal`).
- Today `DEFAULT` (0) means `FULL` for projections and `NONE` for any other kind. `NONE` blocks
  everyone, the serving context included: `StateSubscriberSpec` throws
  `InsufficientVisibilityError` while building the model of the subscriber class, and
  `EntityStateChangedFilter` drops `EntityStateChanged` for the entity.
- A subscriber class cannot know at model-building time which context it will be registered in,
  nor which context serves the state. So "same context" can be checked only by the context.
- `Stand.execute()` validates every query with `QueryValidator` (needs `QUERY`), including the
  server-side `select()` of process managers (`QueryingClient`). `select()` always queries the
  context of the process manager.
- Other contexts get state updates through `IntegrationBroker`: `StateUpdatePublisher` per state
  type, and `DomesticEventPublisher` for receptors taking raw `EntityStateChanged` events (that
  channel carries the updates of all states). Neither checks visibility, since `NONE` posts
  nothing today.
- `CatchUp` and `ShardMaintenance` process managers (System context) declare no visibility, so
  the default flip would make them `PUBLIC`.
- Repositories and dispatchers join a context only through its builder; probes
  (`BoundedContext.install(Probe)`) add event dispatchers after the build.

## Decisions (Q&A of 2026-12-01)

1. **Two levels.** `PUBLIC` — clients can subscribe to and query the state; receptors of other
   contexts can subscribe to it. `INTERNAL` — only receptors of the serving context can subscribe
   to the state and query it. The name avoids confusion with the `private` modifier.
2. **`PUBLIC` is the default** for every kind of entity, so that users share information freely
   when they start; they learn `INTERNAL` when they need control.
3. **Old values are deprecated.** `DEFAULT` is an alias of `PUBLIC` (both `0`). `SUBSCRIBE`,
   `QUERY`, `FULL` mean `PUBLIC`; `NONE` means `INTERNAL`. `INTERNAL` gets a new number (`5`)
   instead of aliasing `NONE`: descriptors keep only the number of an option value, so an alias
   would hide `NONE` from the compiler warning (decision 6).
4. **No new cross-context query path.** Other contexts subscribe through the broker, as now.
   Entities query only their own context with `select()`. Clients query `PUBLIC` states through
   `QueryService`, and so can other contexts, through the client API (base-libraries#976,
   `PUBLIC` doc, 2026-12-01).
5. **Fail fast + broker guard.** Building a context fails with `InsufficientVisibilityError` if
   one of its receptors subscribes to an `INTERNAL` state that the context does not serve. The
   broker of the serving context never publishes updates of `INTERNAL` states, on the channel of
   the state type or on the channel of raw `EntityStateChanged` events.
6. **Deprecation warnings come from the compiler.** A new core-jvm-compiler issue: warn on
   deprecated `(entity).visibility` values. It reads only the option of the message, so it is
   cheap. core-jvm documents the change; no runtime warning.
7. **core-jvm-compiler#137 is closed as not planned.** Whether a subscriber may follow an
   `INTERNAL` state depends on the context it is registered in. Telling it at compile time needs
   an analysis of how contexts are assembled, which KSP cannot do with acceptable speed and
   complexity.

## Plan

### 1. `base-libraries` (separate PR, part of core-jvm#1758)

- `EntityOption.Visibility` with `option allow_alias = true`, keeping the existing numbers:
  - `PUBLIC = 0` — declared before `DEFAULT`, so it is the Java enum constant;
  - `DEFAULT = 0 [deprecated = true]` — alias of `PUBLIC`;
  - `NONE = 1`, `SUBSCRIBE = 2`, `QUERY = 3`, `FULL = 4`, all `[deprecated = true]`, each saying
    which level it means;
  - `INTERNAL = 5`.
- Docs: the meaning of each level belongs here and nowhere else. Speak of clients and of other
  contexts; no server-only types. Update the `visibility` field docs ("not defined" → `PUBLIC`).
- Migrate the test protos and `EntityStateOptionTest`. Bump the version; publish.

### 2. core-jvm (this branch, breaking, `.870`)

- Bump Base to the published version.
- `EntityVisibility`: two levels. `of()` maps the deprecated values (`NONE` → `INTERNAL`,
  `SUBSCRIBE`/`QUERY`/`FULL` → `PUBLIC`) and ignores the kind.
  Replace `canSubscribe()`, `canQuery()`, `isNotNone()`, `is()`, `isAsLeast()` and the graph
  with `isPublic()` / `isInternal()`. Its docs state the server-side rules.
- `StateSubscriberSpec`: no visibility check.
- Context check: once a context has registered its repositories and dispatchers (and when a probe
  is installed), every `StateUpdateDispatcher` that takes an `INTERNAL` state the context does not
  serve fails the build with `InsufficientVisibilityError`, naming the state, the receptor and
  the context.
- `EntityStateChanged` is posted for both levels: remove `EntityStateChangedFilter`;
  `Repository.eventFilter()` allows all events.
- Broker guard: `BusAdapter` creates no `StateUpdatePublisher` for an `INTERNAL` state;
  `DomesticEventPublisher` skips `EntityStateChanged` of `INTERNAL` states.
- `Stand`: `TopicValidator` and `QueryValidator` require `PUBLIC` for every caller of the client
  API (`QueryService`, `SubscriptionService`, `Client` in-process or over gRPC), whatever context
  it comes from: a Bounded Context using the client API counts as a client (base-libraries#976,
  `INTERNAL` doc). `QueryingClient` (`select()` of an entity in the serving context) is not the
  client API: it queries through a path that skips the visibility check, keeping the other
  validation.
- Server-side docs never paraphrase what `INTERNAL`/`PUBLIC` mean; they link to the enum.
- `VisibilityGuard`: `repositoryFor()` empty for `INTERNAL`; `entityStateTypes()` and
  `BoundedContext.stateTypes(Visibility)` map deprecated arguments.
- `catch_up.proto`, `shard_maintenance.proto`: `visibility: INTERNAL`.
- Migrate test fixtures to `PUBLIC` / `INTERNAL`; drop tests of `QUERY`-only and
  `SUBSCRIBE`-only behavior.
- New tests: deprecated values map; aggregates are `PUBLIC` by default; same-context subscriber
  and `select()` read an `INTERNAL` state; a subscriber in another context fails the build;
  the broker publishes no `INTERNAL` updates on either channel; clients cannot subscribe to or
  query an `INTERNAL` state.
- Docs: `docs/migration/entity-visibility-levels.md` — the default flip (aggregates, process
  managers, and entities become visible to clients and other contexts unless marked `INTERNAL`),
  the mapping, and the extra `EntityStateChanged` events. Fix the stale visibility comment in
  `SpecScanner`. Leave historical ADR text as is.

### 3. Follow-ups

- core-jvm-compiler#140: the deprecation warning (decision 6), filed 2026-12-01.
  core-jvm-compiler#137 closed as not planned on 2026-12-01.
- Downstream repos after the release: `delivery` (`ShardSessionRegistry` is `QUERY`),
  `examples`, `documentation`, `chat-bot`, `spine-ts`.

## Verification

- `base-libraries`: `./gradlew build`.
- core-jvm: `./gradlew clean build` (proto changes), `dokkaGenerate`, `pre-pr` reviewers.
