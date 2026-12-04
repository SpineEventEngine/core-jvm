---
slug: reject-subscribe-in-process-managers
branch: claude/reject-subscribe-in-procman-3cf975
owner: claude
status: in-progress
started: 2026-12-04
---

## Goal

Building the model of a handler class fails when the class has receptors it would never
call. Today the runtime ignores them without any signal. The error names the class and each
misplaced method, and tells what to do instead.

The rules and their texts live in one public API, `io.spine.server.model.HandlerKind`, so that
the CoreJvm Compiler checks the same rules at compile time, with the same texts. The runtime
check covers code compiled without the compiler.

## Context

- Each handler kind reads only its own receptor annotations, and only in the methods the class
  declares itself: `ReceptorScan` reads `getDeclaredMethods()` of the class, of every access
  level. Everything else is dropped silently.
- Kinds (base classes do not derive from one another; `Async*` variants derive from them):

  | Kind             | Base class             | Reads                           |
  |------------------|------------------------|---------------------------------|
  | aggregate        | `Aggregate`            | `@Assign`, `@React`             |
  | process manager  | `ProcessManager`       | `@Assign`, `@React`, `@Command` |
  | projection       | `Projection`           | `@Subscribe`                    |
  | event reactor    | `AbstractEventReactor` | `@React`                        |
  | event subscriber | `AbstractSubscriber`   | `@Subscribe`                    |
  | command assignee | `AbstractAssignee`     | `@Assign`                       |
  | commander        | `AbstractCommander`    | `@Command`                      |

- Rules, for a handler class `C`: a method annotated with a receptor annotation is misplaced if
  (1) the kind does not read the annotation, wherever in the hierarchy the method is declared;
  or (2) a supertype declares it with an annotation the kind reads, and `C` declares no
  override with the same annotation (private and static methods are always reported).
  The hierarchy is `C`, its superclasses below the kind's base class, and the interfaces
  these implement, transitively. Overriding follows the JVM: the same name and the exact
  parameter types once the supertype's type variables are resolved (so generic contracts
  such as `SingleCommandAssignee` stay valid), a package-private method only from its own
  package, and transitively through a class in between.
- `CommanderClass.delegateFor()` builds a commander class for process managers, so the
  commander check runs only on the `asCommanderClass()` path.

## Plan

1. `HandlerKind` (public, Kotlin): the seven kinds, `reads()`, `unreadReceptor()`,
   `inheritedReceptor()`, `of()`, `receptorAnnotations`, `SUPPRESSION_ID = "MisplacedReceptor"`
   (honored only at compile time).
2. `ReceptorPlacement.checkReceptorPlacement(cls, kind)` (internal) walks the hierarchy and
   throws `MisplacedReceptorError` (public `ModelError`).
3. One call per model class: `AggregateClass`, `ProcessManagerClass`, `ProjectionClass`,
   `EventReactorClass`, `EventSubscriberClass`, `AssigneeClass`, `CommanderClass`.
4. Fixtures fixed earlier on this branch: `CommandDispatcherRegistryTestEnv.NoCommandsProcessManager`
   (`@Subscribe` → `@React`), `bc.given.ProjectProcessManager` (no-op `@Subscribe` removed).
5. Specs: `HandlerKindSpec`, `MisplacedReceptorSpec` (fixtures in `model/given/receptor/`,
   negative ones carry `@Suppress("MisplacedReceptor")`).

## Text changes against the plan

- The reason for an unread `@Assign` is "are not command assignees", not "do not handle
  commands": commanders handle commands with `@Command`, so the latter contradicted the hint.
- The reason for an unread `@React` is "do not react to events", not "do not react on events"
  (idiomatic; suggested by the compiler session, which pins the same text).
- The inherited-receptor advice is "Override the method in `C`, or move it there if it cannot
  be overridden, and annotate it with `@X`." (the owner's choice, 2026-12-04): the former
  "Override the method in `C` and annotate the override" could not be followed for a `final`
  (Kotlin's default), `private`, or `static` superclass method.
- The inherited-receptor text says "declared in a supertype of `C`", not "a superclass of",
  since interfaces are checked too (below).

## Interfaces (the owner's choice, 2026-12-04)

- Both rules apply to the methods (abstract, default, static, private) of the interfaces that
  `C` or its superclasses below the base class implement, directly or through other
  interfaces. Without this, an interface default method with a receptor annotation, a likely
  way around the new rejection of inherited receptors, would be silently dead.
- No interface declares a receptor in core-jvm, core-jvm-compiler, examples, delivery,
  chat-bot, gcloud-jvm, or jdbc-storage (5,377 files scanned).

## Review fixes

- Overrides match by the exact parameter types once the superclass type variables are
  resolved for the class (Guava `TypeToken`), so an overload with a narrower parameter no
  longer counts as an override.
- `receptors` and `receptorAnnotations` are immutable for Java callers too.
- Pre-PR review (2026-12-04): `reads()` is `internal`, as the public `receptors` answers
  the same question and the compiler iterates it for rule 2; the error text and
  the override matching share one `Method.plainName()`; `HandlerKindSpec` names
  the arguments of the texts.
- Copilot on PR #1780: names match exactly, not up to a `$` sign, which merged unrelated
  names and `internal` names of different modules. A `public` override of an `internal`
  method (`on` plus a bridge `on$module`) is recognized by the bridge with the exact name.
  A package-private method is overridden only from its own package, or through a class of
  that package which overrides it. Package-private methods need Java fixtures
  (`given/receptor/other/PackagePrivateReactors.java`): Kotlin has none.

## Follow-ups

- core-jvm-compiler adopts `HandlerKind` (both rules, the suppression); it builds against
  `2.0.0-SNAPSHOT.884` from Maven Local until core-jvm publishes.
- Dead `@React` methods in `InvalidCommander` / `InvalidSubscriber` (signature-test fixtures)
  will need the suppression or removal once core-jvm adopts that compiler.

## Verification

- [x] PM-only check: spec 6 of 6, 5 of 6 fail without the check; `./gradlew build dokkaGenerate`
  green, `:server:test` 2880 tests (2026-12-04, commit `fadaddd0d3a`).
- [x] `HandlerKindSpec` 13 of 13, `MisplacedReceptorSpec` 23 of 23. With the check turned off
  (before the review fixes), the 15 rejecting cases then present failed and the 4 accepting
  ones passed (2026-12-04).
- [x] `./gradlew build dokkaGenerate` green after the review fixes: `:server:test` 2910,
  `:server-testlib:test` 162, `:server-otel:test` 22, all passing; `:server:detekt` 0 findings
  (2026-12-04).
- [x] Interfaces: `MisplacedReceptorSpec` 26 of 26, `HandlerKindSpec` 13 of 13; without the
  interface walk, exactly the 2 interface rejection cases fail (2026-12-04).
- [x] `./gradlew build dokkaGenerate` green with interfaces: `:server:test` 2913,
  `:server-testlib:test` 162, `:server-otel:test` 22, all passing; detekt 0 findings. One
  earlier run failed a timing case of `InMemoryCatchUpTest` that passed on re-run (2026-12-04).
- [x] `2.0.0-SNAPSHOT.884` republished to Maven Local for the compiler session (20:54 WET).
