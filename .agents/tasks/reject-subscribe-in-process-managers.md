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
  or (2) a superclass declares it with an annotation the kind reads, and `C` declares no
  override with the same annotation (private and static methods are always reported).
  Overrides match by name and by assignable parameter types, so the generic contract of
  `SingleCommandAssignee` stays valid.
- `CommanderClass.delegateFor()` builds a commander class for process managers, so the
  commander check runs only on the `asCommanderClass()` path.

## Plan

1. `HandlerKind` (public, Kotlin): the seven kinds, `reads()`, `unreadReceptor()`,
   `inheritedReceptor()`, `of()`, `receptorAnnotations`, `SUPPRESSION_ID = "MisplacedReceptor"`
   (honored only at compile time).
2. `ReceptorPlacement.checkReceptorPlacement(cls, kind)` (internal) walks the hierarchy and
   throws `MisplacedReceptorError` (public `ModelError`, moved from
   `procman.model.SubscriberInProcessManagerError`).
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

## Review fixes

- Overrides match by the name without the Kotlin `internal` suffix (a `public` override of an
  `internal` method is `on` plus a bridge `on$module`), and by the exact parameter types once
  the superclass type variables are resolved for the class (Guava `TypeToken`), so an overload
  with a narrower parameter no longer counts as an override.
- `receptors` and `receptorAnnotations` are immutable for Java callers too.

## Open

- The inherited-receptor text says "Override the method in `C`", which a `final` (Kotlin's
  default), `private`, or `static` superclass method cannot be. The text is shared with the
  compiler, which pins it.
- Interfaces are not walked: a default method with a receptor annotation in an interface that
  a handler class implements is still never called, without an error.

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
- [x] `2.0.0-SNAPSHOT.884` published to Maven Local for the compiler session (20:25 WET).
