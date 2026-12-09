---
slug: stand-to-kotlin
branch: claude/upbeat-hodgkin-8078a9
owner: claude
status: in-progress
started: 2026-12-08
---

## Goal

Convert `Stand` and `Stand.Builder` to Kotlin, and make their 11 `@Internal` members
`internal`, as issue #1776 asks. The Kotlin code of other modules then cannot call them.
Convert the Java callers of these members too, and the classes those callers lean on, so
that no member needs `@JvmName`.

## Context

- Issue: https://github.com/SpineEventEngine/core-jvm/issues/1776
- `ReadSideFilters` is already an `internal` Kotlin class, so `subscribe(…, ReadSideFilters)`,
  `execute(…, ReadSideFilters, …)` and `Builder.setReadSideFilters()` must be `internal`
  anyway.
- Java can call an `internal` member only through `@JvmName`, which makes it public in
  the bytecode under its plain name. Converting the callers avoids that.
- Kotlin's `protected` is subclass-only. `register(Repository)` and
  `registerEventDispatcher()` of `BoundedContext` have Kotlin callers that are not
  subclasses, so they become `internal`, and their Java callers convert too.
- Not in scope: the CoreJvm Compiler migration, which runs in another session. No build
  or dependency changes here, except the version bump.

## Converted files

- Production: `Stand`, `QueryService`, `SubscriptionService`, `BoundedContextBuilder`,
  `BoundedContext`, `DomainContext`, `SystemContext`, `CommandService`,
  `DefaultSystemWriteSide`. The last one reads the configuration of `SystemContext`, whose
  type (`SystemConfig`) is package-private Java, so the accessor can only be `internal`.
- Tests: `StandTest` → `StandSpec`, `MultiTenantStandTest` → `MultiTenantStandSpec`,
  `BoundedContextBuilderTest` → `BoundedContextBuilderRegistrationSpec`
  (`BoundedContextBuilderSpec` already exists), `SubscriptionServiceTest` →
  `SubscriptionServiceSpec`.

## Plan

- [x] Rename the files with `git mv` in commits of their own, so that `git log --follow`
      keeps the history. Then one conversion commit per class or pair of tests.
- [x] `Stand`: the public API stays. The 11 members become `internal`; `post()` becomes
      `@VisibleForTesting internal`. The private constructor takes values instead of
      the builder, since Kotlin's outer class cannot read the private members of a nested
      class.
- [x] `QueryService` and `SubscriptionService`: `of()` in the companion with `@JvmStatic`.
      The overrides take non-null requests, so a `null` request from Java gets an NPE.
- [x] `BoundedContextBuilder`: the public API stays; `assumingTests()` goes into
      the companion with `@JvmStatic`. The package-private members become `internal`.
- [x] `BoundedContext`: the public API stays. `register()`, `registerEventDispatcher()`,
      `registerCommandDispatcher()`, `commandTypes()`,
      `checkStatesSubscribedByRepositories()` and `nameForLogging()` become `internal`.
      `internalAccess()` keeps a direct call to `allowOnlyFrameworkServer()`, which
      counts stack frames.
- [x] `DomainContext` becomes an `internal class`; `SystemContext` keeps its public
      `@Internal` members; `CommandService` follows `QueryService`.
- [x] Preconditions are Kotlin's (`require`, `check`, `checkNotNull`), not Guava's.
- [x] Remove the `@JvmName` annotations of `BoundedContextBuilder` and
      `SubscriptionService.findContextOf`.
- [x] Tests follow the `kotlin-jvm-tester` skill and keep their case counts: 53 `Stand`
      executions (26 single-tenant, 27 multi-tenant), 23 builder cases, 19 subscription
      cases. `NullPointerTester` stays; `LoggingTest` becomes `LogRecorder`.
- [x] Bump the version to `2.0.0-SNAPSHOT.910` (breaking: the members were public in
      the bytecode).
- [x] Verify: `./gradlew :server:clean`, then `./gradlew build dokkaGenerate`. Read the
      test counts and the detekt reports; commit the dependency reports.
- [x] Review with the `kotlin-engineer`, `spine-code-review` and `review-docs` agents.
- [ ] Push and open a PR that fixes #1776.

## Log

- 2026-12-08 — explored the callers; plan written.
- 2026-12-08 — `Stand`, the services, the builder and the `Stand` tests converted.
- 2026-12-09 — `BoundedContext`, its subclasses, `CommandService` and the two remaining
  tests converted; the `@JvmName` annotations removed.
- 2026-12-09 — reviewed. Fixes from the review: the constructor of `InternalAccess` checks
  its caller, since Java sees it as `public`; `tracerFactory` became `internal`, since
  `@Internal` cannot reach its getter.
- 2026-12-09 — the owner asked to drop the handling of `null` requests: the services take
  non-null requests, and `ServiceDelegate` is back to its `master` version.
