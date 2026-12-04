---
slug: reject-subscribe-in-process-managers
branch: claude/reject-subscribe-in-procman-3cf975
owner: claude
status: in-progress
started: 2026-12-04
---

## Goal

Building the model of a process manager class fails when the class declares methods
annotated with `@io.spine.core.Subscribe`. Today the runtime ignores such methods without
any signal. The error names the process manager class and each offending method, and tells
the developer to use `@React` to handle events in a process manager.

This is the runtime safety net for the compile-time check that core-jvm-compiler is adding
(task `reject-subscribe-in-process-managers` in that repository): it covers code compiled
without the CoreJvm Compiler.

## Context

- `ProcessManagerClass` builds its receptors from `@Assign` (`AssigneeEntityClass`),
  `@React` (`ReactorClassDelegate`), and `@Command` (`CommanderClass`). No subscriber
  signature is scanned for a process manager, so `@Subscribe` methods never run.
- Every path that composes a process manager builds its model class through
  `ProcessManagerClass.asProcessManagerClass()`: `ProcessManagerRepository.toModelClass()`,
  `DefaultProcessManagerRepository` (eagerly, so `DefaultRepository.of()` fails at once),
  and `ProcessManager.modelClass()`. The `ModelClassValue` keeps nothing when the creation
  throws, so every request fails again.
- `ReceptorScan` reads only `getDeclaredMethods()` of the class itself, of every access level.
  A method declared in a superclass is never a receptor of the subclass. So a `@Subscribe`
  method is dead whether it is public or not, and whether the process manager class declares
  it or inherits it from an abstract superclass. The check covers all these cases.
- The codebase gives specific model errors classes of their own: `DuplicateReceptorError`,
  `HandlerFieldFilterClashError`, `InsufficientVisibilityError`. A dedicated `ModelError`
  subclass matches this style.
- Aggregates have the same gap: `AggregateClass` scans `@Assign` and `@React` only, so their
  `@Subscribe` methods are ignored too. Out of scope; reported only.

## Plan

1. New Kotlin class `io.spine.server.procman.model.SubscriberInProcessManagerError`
   (`server/src/main/kotlin/...`), a public `ModelError` with an `internal` constructor
   `(processManagerClass: Class<*>, subscribers: Collection<Method>)`. Its message:

   ```
   The process manager class `com.acme.TaskProcess` declares methods annotated with
   `@Subscribe`: `com.acme.TaskProcess.on(TaskAdded)`, `com.acme.BaseProcess.on(TaskDone)`.
   A process manager never calls such methods. Use `@React` to handle events in a process
   manager.
   ```

   (one line; "a method" for a single one). Methods are listed by `Method.reference()`,
   sorted, so the message is stable and names the class that declares each method.
2. `ProcessManagerClass` constructor: right after `super(cls)`, a private static
   `checkNoSubscribers(cls)` walks `cls` and its superclasses up to `ProcessManager`
   (exclusive), collects declared non-bridge, non-synthetic methods annotated with
   `@Subscribe`, and throws the error if there are any.
3. Fixtures:
   - `CommandDispatcherRegistryTestEnv.NoCommandsProcessManager`: turn the three
     `@Subscribe` methods into `@React` methods returning `NoReaction`. The fixture stands
     for "a process manager that handles events but no commands" (see
     `CommandDispatcherRegistryTest.acceptEmptyProcessManagerRepository`); `@React` is what
     its author meant.
   - `bc.given.ProjectProcessManager`: remove the `@Subscribe` method. It is a no-op
     ("Do nothing, just watch"), and no test relies on it.
   - No other process manager in the repository declares `@Subscribe` (grep of all modules,
     `test` and `testFixtures` included).
4. Kotlin spec `server/src/test/kotlin/io/spine/server/procman/model/SubscriberInProcessManagerSpec.kt`
   with fixtures in `.../procman/model/given/ProcessesWithSubscribers.kt`:
   - a process manager with a `@Subscribe` method is rejected with the exact message;
   - all the methods are listed, an `internal` and a `private` one;
   - a method inherited from an abstract process manager class is rejected;
   - adding such a class to a context (`add(Class)`, so `DefaultRepository.of()`) fails;
   - a custom repository of such a class fails when the application is built;
   - a process manager with `@React` methods is accepted, by the model and by a context.
5. Bump `version.gradle.kts` to `.884` (master is at `.883`, no open PRs), then
   `./gradlew :server:test`, `./gradlew build dokkaGenerate`. Commit only when asked.

## Open

- **The KSP check will reject the negative fixtures of step 4.** It runs on every `ksp*`
  configuration, `kspTest` included, and flags any `@Subscribe` function of a class assignable
  to `ProcessManager`. Once core-jvm adopts that compiler, the spec's fixtures stop compiling.
  Proposed: the KSP check honors a suppression (`@Suppress` in Kotlin, `@SuppressWarnings` in
  Java) with an ID agreed with the compiler session, and the fixtures carry it. The
  alternative, compiling the fixtures at test time with `javax.tools`, keeps the tests
  independent of the compiler but is heavy.

## Verification

- [x] `SubscriberInProcessManagerSpec`: 6 of 6 pass with the check; 5 of 6 fail without it
  (only the "accept" case passes) (2026-12-04).
- [x] Version bumped to `.884` in the working tree, not committed (master `.883`, no open PRs).
- [x] `./gradlew build dokkaGenerate`: green, `:server:test` 2880 tests, `:server:detekt` and
  `:server:dokkaGenerate` ran (2026-12-04).
