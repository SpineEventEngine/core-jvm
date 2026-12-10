---
slug: app-black-box
branch: claude/epic-agnesi-16bb9d
owner: claude
status: in-progress
started: 2026-12-10
---

## Goal

Add a test fixture for Application Queries to `server-testlib`: `AppBlackBox`, a black box
over an application of several Bounded Contexts. This is the test API part of
SpineEventEngine/core-jvm#1779. The pages for the `documentation` repository are not in
this task.

## Context

- #1777 added Application Queries, #1775 added read-side filters. `server-testlib` covers
  neither.
- `BlackBox` tests one context. `BlackBox.from(Application)` refuses an application of
  more than one context. An Application Query exists to join the data of several contexts,
  so a test of one needs several contexts.
- The tests of `server` use their own fixture, `BoardServer` in
  `server/src/test/kotlin/io/spine/server/given/AppQueryTestEnv.kt` (55 tests).
- `BlackBox` is bound to one context in its constructor and in `ClientFactory`: both read
  `application.contexts().get(0)`. `assertQueryResult()`, `subscribeTo()`, and `clients()`
  already go through the services of the application.
- A context accepts one probe, and the probe sees only the signals posted after it is
  installed.
- The log of an application is fixed when the application is built. `DefaultLog` is
  `internal` to `server`.
- The Board and the Users contexts, `board_queries.proto`, and the handlers of the queries
  are in `server/src/testFixtures`. `server-testlib` does not depend on these fixtures now,
  and the fixtures depend on the main code of `server-testlib`.

## Decisions of the discussion with the owner (2026-12-10)

1. `AppBlackBox` is a new class. `BlackBox` keeps its focus on one context.
   The rule that keeps them apart: `BlackBox` tests the behaviour of one context;
   `AppBlackBox` tests what a reader of the application gets.
2. `app.context(name)` returns the `BlackBox` of a context. A test prepares data through
   it, and may use its assertions.
3. `app.receivesCommand()` is in: a test that prepares data with commands does not need to
   know which context handles a command. The application receives no events: it has no
   `EventBus`, so `app.receivesEvent()` would describe what the domain does not have.
   Events go through `app.context(name)`.
4. The tenant, the actor, and the time zone are set once on `AppBlackBox`. They apply to
   every context box and to the queries.
5. Running a query gives a typed value, and a Truth subject checks the outcome.
   `run(query)` returns the `Response`, as `ClientRequest.run()` does.
6. No unit-test helpers now: neither a test `AppQueryContext` nor a test `ReadSideContext`.
   A stubbed read does not apply the conditions of the query of a handler, so it removes
   the part worth testing. The constructor of `RefusedReadException` stays `internal`.

## Design

A test in Kotlin:

```kotlin
val app = appBlackBox {
    add(boardContext())
    add(usersContext())
    add(ReadBoardStatsHandler())
}

app.withTenant(acme).withActor(alice)
app.receivesCommand(createCard { id = card; title = "Ship it" })
app.context("Users").receivesEvent(userLoggedIn { user = bob })

val stats = app.run(readBoardStats { status = OPEN })
stats.shouldNotBeNull().cards shouldBe 1

app.assertAppQuery(readBoardStats { status = OPEN }).isRefusedWith(TENANT_ERROR)
```

`AppBlackBox` (Kotlin, package `io.spine.testing.server.blackbox`):

| Member | What it does |
|---|---|
| `appBlackBox { }`, `AppBlackBox.from(Application.Builder)` | Creates the fixture. Sets a test server environment if the builder has none. |
| `withTenant()`, `withActor()`, `in()` | Apply to every context box and to the queries that follow. `withTenant()` registers the tenant in the application. |
| `context(name): BlackBox` | The box of the context. The same instance on each call. |
| `receivesCommand()`, `receivesCommands()` | Find the context that handles the command type, and post through its box. |
| `run(query): R?` | The typed `Response`, or `null` if a read-side filter removed it. A refusal fails the test. |
| `assertAppQuery(query)` | The Truth subject of the outcome. |
| `close()` | Closes the application and the clients of the boxes. |

`AppQueryResultSubject` (Kotlin, package `io.spine.testing.server.query`):
`hasResponseThat()`, `hasNoResponse()`, `isRefusedWith(errorCase)`.

How it works:

- The fixture creates one `BlackBox` for each context when it is created, because of
  the probes.
- A command goes to the context whose `CommandBus` has the class of the command
  registered, and is posted with `receivesCommand()` of the box of that context. So the box
  leaves the command out of `assertCommands()`, as it does for its own posts. A command
  that no context handles fails the test with a message that names the type.
- `withTenant()` sets the tenant in the boxes of the multi-tenant contexts. In
  an application with no multi-tenant context it throws `IllegalStateException`, as
  `BlackBox.withTenant()` does for a single-tenant context.
- A query runs in process through `QueryService.of(application).execute()`, with
  the actor, the tenant, and the time zone of the fixture. So it passes the checks and
  the filters of a query of a client.
- The fixture listens to the log of the application. Before it builds the application, it
  replaces `builder.applicationLog` with the internal `ExplainingLog`. It passes each
  record on to the log that the test had set. If the test set none, it writes the record
  with Spine Logging. No change in `server` is needed.
- A test that checks the records of the log passes a public `RecordingLog` to the builder.
  It works for an application without `AppBlackBox` too. The result of a refused query
  stays internal (the owner, 2026-12-10).
- When `run()` meets a refusal, the failure message of the test names the error case and
  the reason recorded in the log: the `AppQueryExecutionFailed` record of a failed handler
  or filter, or the reason of a refused request. A test that expects a refusal calls
  `assertAppQuery(query).isRefusedWith(errorCase)`, so `AppBlackBox` needs no switch like
  `tolerateFailures()`.
- The package-private constructors of `BlackBox`, `StBlackBox`, and `MtBlackBox` take
  the application and the name of the context (asked by the owner on 2026-12-10).
  `ClientFactory` takes the application and the context that `BlackBox` found. Nothing
  public changes in them.
- The log has records with no ID of the query: a refusal of an invalid query is written as
  text. So the fixture takes the records written while the query runs, and does not look
  for the ID.
- A query of a multi-tenant application has no tenant until `withTenant()` is called.
  So a test can check the refusal of a query without a tenant.

Proposed by Claude, and not commented on by the owner:

- The fixture is created only from an `Application.Builder`, because of the log.
  `AppBlackBox.from(Application)` is left out.
- `close()` of a context box keeps closing the whole application. The docs of
  `AppBlackBox.context()` say so.
- Left out: `tolerateFailures()` on `AppBlackBox` (a test calls it on a context box),
  a JUnit base class like `ContextAwareTest`, and entity queries, subscriptions, and
  `clients()` at the level of the application.

## Plan

One pull request.

- [x] 1. `BlackBox`, `StBlackBox`, `MtBlackBox`, `ClientFactory`: the context is given, and
      is not the first one of the application. `BlackBox.from(Application)` keeps its check
      of one context.
- [x] 2. `ExplainingLog` (`internal`) in `server-testlib`.
- [x] 3. `AppBlackBox` with `appBlackBox { }` and `from(Application.Builder)`: the context
      boxes, `withTenant()`, `withActor()`, `in()`, `context()`, `close()`.
- [x] 4. `receivesCommand()` and `receivesCommands()`.
- [x] 5. `AppQueryResultSubject`; `run()` and `assertAppQuery()`.
- [x] 6. Specs in `server-testlib`: `AppBlackBoxSpec`, `ExplainingLogSpec`,
      `AppQueryResultSubjectSpec`, and `AppBlackBoxJavaSpec`. They use the Board and
      the Users contexts through `testFixtures(project(":server"))`. Gradle accepts
      the dependency.
- [x] 7. `AppQueryHandlerJavaSpec` of `server` uses `AppBlackBox`. `BoardServer` stays as it
      is: its tests send broken `AppQuery` messages, and compare the records of the log
      with the exact request. `AppBlackBox` hides both the request and the application.
- [x] 8. Docs: KDoc of the new classes, and the `package-info.java` files of the `blackbox`
      and the `query` packages.
- [x] 9. Version bump (`.952`), dependency reports, `pre-pr`.
- [x] 10. Public `RecordingLog` in `io.spine.testing.server`, moved from the tests of
      `server`. It replaces the logs that the specs of `server-testlib` had.

## Verification

- `./gradlew check dokkaGenerate` before the bump, then `./gradlew build dokkaGenerate`,
  with `JAVA_HOME` set to Corretto 17. Read the test counts of `:server-testlib:test` and
  `:server:test`.
- Mutation checks, done on 2026-12-10: with the routing of `receivesCommand()` broken, with
  the tenant or the actor not passed to the boxes, and with the refusal check of `run()`
  removed, the specs fail.
- `detekt` for `server-testlib`; `detektTestFixtures` if the fixtures of `server` change.

## Not in this task

- The pages about Application Queries and read-side filters in
  SpineEventEngine/documentation: a session of its own in that repository.
- Test implementations of `AppQueryContext` and `ReadSideContext` (decision 6).
