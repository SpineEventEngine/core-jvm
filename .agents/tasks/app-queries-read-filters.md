---
slug: app-queries-read-filters
branch: app-queries
owner: claude
status: in-progress
started: 2026-12-03
---

## Goal

Bring two features of Spine TS (spine-ts PR #21) to core-jvm:

- **Application Query.** The application declares one Proto request and one Proto response,
  and writes the code that connects them. The code may read entity states of several
  Bounded Contexts.
- **Read-side filter.** A policy for one Proto type. It keeps, changes, or removes a message
  of that type on its way to a reader, whichever query or subscription returned it.

The 2020 draft "Named Queries" (core-jvm-compiler#35) asked for the first one.

## Owner's answers (2026-12-03)

1. Handlers and filters learn about the reader from `ActorContext` only. A verified
   principal (reader admission, authority facts) is a later feature.
2. Code generation is a new small plugin in CoreJvm Compiler. The marker interface
   (`AppQueryMessage<R>`, a working name) and `MessageFile.QUERIES` go to Base.

## What we take from Spine TS, and what we do not

| Taken as is | Not taken (TypeScript or Node specific) |
|---|---|
| `spine/client/app_query.proto`, `QueryService.Execute` (same field numbers) | `spine-metadata.ts`, bootstrap import, build-time handler discovery |
| `*queries.proto` with nested `Query` and `Response`; half a pair fails the build | Detached message copies (Java messages are immutable) |
| One handler per `Query` type, registered by the application | Async filters, per-subscription queue, `subscriptionQueueCapacity` |
| Filter per Proto type, `nested` flag, traversal rules, registration order | `principal`, `authorityFacts`, reader admission, Gateway forwarding |
| Removed entity state in a subscription becomes `no_longer_matching`; removed event is dropped | Stored subscription records, reader binding, Agent history reads |
| Context filters run before application filters | gRPC `INVALID_ARGUMENT` with error details (we answer with `ErrorCase`) |

## Design

### Declaration and generated code

- The file name ends with `queries.proto`, as `commands.proto` does (`MessageFile`). Spine TS
  wants `_queries.proto`, so a model shared with TS uses the underscore form.
- Only top-level messages are looked at. Nested `Query` and `Response`: an App Query.
  Neither: an ordinary message. One of the two: a compile error with file and line.
- Generated: `ReadBoardStats.Query implements AppQueryMessage<ReadBoardStats.Response>`.
  The Proto envelope keeps the name `AppQuery` for wire compatibility with TS.

### Application Queries

- `io.spine.server.query.AppQueryHandler<Q : AppQueryMessage<R>, R : Message>` with
  `execute(query: Q, context: AppQueryContext): R`.
- `AppQueryContext`: `actorContext`, and `run(query: EntityQuery<*, S, *>): List<S>`.
- Registration: `Application.Builder.add(handler)`. Two handlers of one `Query` type fail
  `build()` with `DuplicateAppQueryHandlerException`.
- The types of a handler come from its generic arguments (`GenericTypeIndex`, as `Entity`
  and `Repository` do).
- `QueryService.execute()` gets a second `ServiceDelegate`; the request goes through
  `serveNoContext()`: invalid envelope or `Query` → `INVALID_REQUEST`; no handler, unknown
  or internal type → `UNSUPPORTED_REQUEST`; unregistered tenant → `TENANT_ERROR`; handler or
  filter failure → `INTERNAL_ERROR`; else `AppQueryResponse` with one packed `Response`, or
  none if a filter removed it.
- Records go to `Application.log()`. `RefusedRequest` gets `client.AppQuery app_query = 6`.
- Child reads go through `Stand.execute()`, the public path: internal states are refused,
  context filters apply. A refused child read answers the App Query with the error case of
  the refusal. Tenancy of child reads is strict, as in `ServiceDelegate`.
- Client: `ClientRequest.run(AppQueryMessage<R>): R?`; `null` means a filter removed
  the response.

### Read-side filters

- `io.spine.server.stand.ReadSideFilter<M : Message>(nested: Boolean = false)` with
  `filter(message: M, context: ReadSideContext): M?`.
- `ReadSideContext`: `actorContext`, `operation` (the `Query`, the `Subscription`, or
  the `AppQuery`), `enclosingAppQuery`, `producingContext`, `parent`, `field`.
- Engine: root filters of the type in registration order, the first `null` removes; then,
  if any filter is `nested`, depth-first over Proto descriptors (singular fields and set
  `oneof` members, repeated fields in index order, map values in sorted key order, `Any`
  payloads). Only `nested` filters run below the root. An `Any` of an unknown type fails
  the read when a nested filter is installed.

| Path | Context filters | Application filters |
|---|---|---|
| `QueryService.Read` | `Stand.execute()`, each state | `QueryService`, each state |
| Entity subscription | before delivery; removed state → `no_longer_matching` | `SubscriptionService` callback, same rule |
| Event subscription | event message; removed event is not delivered | same |
| App Query child read | yes | no |
| App Query response | no | yes, also nested |
| `ProcessManager.select()` | yes, for the actor of the handled signal | no |

Differences from TS, on purpose:

- `filter()` blocks. For a subscription it runs on the thread that delivers the update.
- A failing filter never lets the message through. A query answers `INTERNAL_ERROR`.
  A subscription update is withheld and the failure is logged, as `UpdateHandler` does when
  matching fails.

A domain context and its System context share one `SubscriptionRegistry`, and entity
updates arrive through the System context's `EventTap`. So the context filters are kept
with the shared registry, not with one `Stand`.

## Plan

Four pull requests:

| # | Repository | Content | Depends on |
|---|---|---|---|
| 1 | base-libraries | `AppQueryMessage<R>`, `MessageFile.QUERIES` | none |
| 2 | core-jvm-compiler | `app-query` plugin, `forAppQueries { }`, `app-query-tests` | 1 published |
| 3 | core-jvm | Read-side filters (`.883`) | none |
| 4 | core-jvm | Application Queries (`.884`) | 1, 2 published; 3 merged |

PRs 1 and 2 each run in a session of their own repository. PR 1 is
SpineEventEngine/base-libraries#978: merged, Base `2.0.0-SNAPSHOT.472` is published.
PR 2 is SpineEventEngine/core-jvm-compiler#145 (CoreJvm Compiler `2.0.0-SNAPSHOT.124`,
in Maven Local): not merged on 2026-12-04. PR 3 is SpineEventEngine/core-jvm#1775: merged.

### PR 3: read-side filters (merged, #1775)

- [x] `ReadSideFilter`, `ReadSideContext`, `ReadSideOperation`, `ReadSideField`, and
      the engine `ReadSideFilters` (with `FilterStage`) in
      `server/src/main/kotlin/io/spine/server/stand/`.
- [x] `BoundedContextBuilder.addReadSideFilter()`; `Stand` filters in `execute()` only.
- [x] Subscription updates filtered before delivery (shared registry).
- [x] `Application.Builder.addReadSideFilter()`; `QueryService` and `SubscriptionService`
      apply the application filters.
- [x] Specs: engine traversal, query path, both subscription kinds, the two levels and
      their order, failure handling. 61 tests; with filtering switched off in `Stand` and
      `SubscriptionRecord`, 19 of them fail. The reads of `select()` got their specs after
      the review: `ProcessManagerReadSideFilterSpec`, and new tests in `QueryingClientSpec`.
- [x] `check dokkaGenerate` (2838 server tests, 0 failures); version `.883` (commit
      `a8376167f5e`); the three reviewers of `pre-pr` on the working tree, findings applied.
- [x] `clean build dokkaGenerate --no-build-cache` on the final tree: 2845 server tests,
      196 client tests, 0 failures; Dokka for all modules.
- [x] Commit the feature, the `(require).fields` change, and the dependency reports;
      then `pre-pr` for the sentinel of the new HEAD; push; open the pull request:
      SpineEventEngine/core-jvm#1775, opened on 2026-12-03.
- [x] `./config/pull` on this branch: `config` is at `a1a43384`, which holds Dokka at
      2.2.0 (SpineEventEngine/config#854). Dokka 2.3.0 fails `dokkaGenerate` here because
      of two regressions (Kotlin/dokka#4621, Kotlin/dokka#4618), and no Dokka release has
      the fixes. The clean build with Dokka passes: 2874 server tests, 0 failures.

How the code differs from the design above:

- The filters of a subscription travel with its `SubscriptionRecord`. The record gives its
  update handlers a `FilteringCallback`, and keeps the original callback, since the registry
  finds records by the identity of the callback.
- The services do not wrap callbacks. They pass the application filters into
  `Stand.execute(query, observer, outerFilters)` and
  `Stand.subscribe(subscription, targets, outerFilters)`. Several contexts may serve one
  event target through one callback, so only the `Stand` knows the supplying context.
- A removed entity state becomes `no_longer_matching` with the ID of the entity, as in TS.
  So a reader who may not see the entity still learns its ID. The owner's answer of
  2026-12-03 to this point: "Keep as in TS". The KDoc of `ReadSideFilter` says that
  the update has the ID.
- A subscriber gets an event with its context, so the context is filtered too (a review
  finding on #1775). The message of the event stays the returned message. The context is
  a message that the event holds: it goes to the `nested` filters, and so do the messages
  in it, such as the command of a rejection in `rejection.command` and in the deprecated
  `rejection.command_message`.
- Reads from inside a context are filtered, as in TS. The first version of PR 3 left them
  unfiltered. The review of #1775 by armiol (2026-12-04) asked to filter in all cases:
  the filters tell what the actor may see, inside a context or outside it.
  `Stand.executeFromInside()` applies the filters of the context, and not the filters of
  the application. `ProcessManager.select()` reads on behalf of the actor of the signal
  that the process manager handles: the query has the actor, the tenant, and the time zone
  of the signal. Before, the query named the process manager itself as the actor.
  A failing filter fails the method that handles the signal. Loading and storing of
  entities, and the states delivered to `@Subscribe` methods, stay unfiltered.
- The tenant in the query of `select()` also fixes a defect that `master` has: in
  a multi-tenant context `select()` found no states. Its query named no tenant, and
  `TenantAware` replaces a missing tenant with the ID of the single tenant, not with
  the current one. `ProcessManagerReadSideFilterSpec` runs in a multi-tenant context.
  A `QueryingClient` created with an actor name has no tenant of its own. In
  a multi-tenant context its queries now name the current tenant, and fail if there is
  none. Before, such a client also found no states.

Review notes kept for later, not acted on:

- With a `nested` filter installed, every returned message is unpacked and walked through
  `getAllFields()`. If this shows in profiles, walk the message fields of the descriptor
  instead, and create a `ReadSideField` only when a filter is eligible.
- `ReadSideFilter` checks its type argument with `java.lang.reflect.Modifier.isAbstract()`.
  This is one reflection call beyond `GenericTypeIndex`. The owner's answer of 2026-12-03
  to this point: "I see no problems with this." The call stays.
- With a `nested` filter installed, the context of every delivered event is walked too,
  which unpacks the ID of the producer and the IDs of the origin.

Also on this branch, on the owner's request: `TargetFilters` in `filters.proto` moved from
`(required_field)` to `(require).fields`.

### PR 4: Application Queries (branch `app-queries`)

- [x] `app_query.proto`, `QueryService.Execute`, `RefusedRequest.app_query`, and
      the log event `AppQueryExecutionFailed`.
- [x] `AppQueryHandler`, `AppQueryContext`, dispatch, `Application.Builder.add(handler)`.
- [x] `ClientRequest.run()` and `QueryFactory.appQuery()`.
- [x] `ReadSideOperation.AppQueryExecution`; `ReadSideContext.enclosingAppQuery` with
      a default getter; the KDoc of `producingContext` for a response that no single
      context supplies.
- [x] Base `.472`, Compiler `.091`, CoreJvm Compiler `.124`; specs; client round trip.

How it is built:

- `QueryService` has a second delegate, `AppQueryDelegate`. It extends `ServiceDelegate`
  with an empty type dictionary, so every Application Query goes to `serveNoContext()`.
  The checks of the type and of the tenant are those of `ServiceDelegate`.
- `AppQueryExecutor` does the rest: it validates the request, finds the handler, unpacks
  and validates the `Query`, runs the handler, and applies the filters of the application
  to the response. It returns one of four outcomes, and the delegate answers the client.
- A read of a handler goes through the delegate of `QueryService.Read`, with
  the Application Query as `params`. So the read passes every check of a query of
  a client, and the filters of the context. The filters of the application skip it.
  `Stand.execute()` got the fourth parameter for the enclosing Application Query.
- A refused read throws `RefusedReadException` in the handler. If the handler does not
  catch it, the Application Query is answered with the error case of the read.
- Any other exception of a handler answers `INTERNAL_ERROR` and is written to the log as
  `AppQueryExecutionFailed`. This includes a checked exception, which a Kotlin handler may
  throw without declaring it, and `InterruptedException`, after which the thread stays
  interrupted. A `null` returned by a Java handler fails the query the same way.
  The first version caught only `RuntimeException`; the Kotlin review before the pull
  request found the gap.
- The tenant of an Application Query, if given, must be registered in the application,
  also if the handler reads nothing. Spine TS checks the tenant only at each read.
- One Application Query cannot join a multi-tenant and a single-tenant context: a read
  has the tenant of the Application Query, and a single-tenant context refuses a query
  with a tenant.
- `AppQueryHandler` does not call `Modifier.isAbstract()`. A handler whose type argument
  is not a generated class fails when its type URL is taken, with a message that names
  the handler.
- The records of a refused read name the `Query` that the server made for it. The client
  never saw its ID. The log record of the refused Application Query names the state type
  and the ID of the Application Query.

Not in PR 4: an in-process call such as `application.query()`, a limit of results per
read, and a guard against using `AppQueryContext` after the handler returns. Spine TS has
all three.

CI of PR 4 fails until core-jvm-compiler#145 is merged and CoreJvm Compiler `.124` is
published. `config` still has the older versions of Base and the compilers, so
`./config/pull` rolls them back until `config` is updated.

## Follow-up issues

Both are in the v2.0 project:

- SpineEventEngine/core-jvm#1778: the verified identity of the reader (admission of
  a reader, the principal, authority facts).
- SpineEventEngine/core-jvm#1779: the test API for App Queries in `server-testlib`, and
  the pages in the `documentation` repository.

Not an issue: spine-ts does not take `app_query.proto` and `Execute` from core-jvm.
It works on its own copies of the Proto files on purpose.

Filed during the review of PR 3:

- SpineEventEngine/core-jvm#1776: convert `Stand` to Kotlin, and make its `@Internal`
  methods `internal`. PR 3 added three such methods.

## Verification

- `./gradlew check dokkaGenerate` before the bump, then
  `./gradlew clean build dokkaGenerate --no-build-cache` (Proto changes), `JAVA_HOME` set to
  Corretto 17. Read the test counts.
- `detektTestFixtures` for new fixtures; `pre-pr` with its reviewers.
