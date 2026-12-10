---
slug: receptor-checks-for-compiler
branch: claude/receptor-signature-checks-af5516
owner: claude
status: in-progress
started: 2026-12-09
---

## Goal

The core-jvm part of SpineEventEngine/core-jvm-compiler#148: the runtime rejects every
receptor that the CoreJvm Compiler is going to report at compile time, and exposes the
rules and the texts of the errors as public API in `io.spine.server.model`, so the KSP
checks share them instead of repeating them.

Decided by the owner (relayed by the session which started this work):

- the deprecated `io.spine.server.model.Nothing` and `io.spine.server.model.DoNothing`
  become errors at runtime and at compile time;
- `InsufficientVisibilityError` stays runtime-only.

## Findings

- No test or fixture refers to the deprecated `Nothing` any more: the fixtures named
  `…Nothing` (`AssigneeReturnsNothing`, `ReEitherWithNothing`, …) already return
  `io.spine.server.event.NoReaction`. The only users are `MethodResult`, `Element`,
  `Just.nothing`/`Just.nothing()` and the `io.spine.server.model.NoReaction` alias.
  Nothing uses the deprecated `DoNothing`.
- Once `Nothing` leaves the ignored results, a `@React` receptor returning it would pass
  `RETURN_TYPE` (it is an `EventMessage`) and its result would be posted as an event.
  So the new error is what keeps such a receptor out, not a side effect.
- `ModelClass` calls `checkReceptorPlacement()` before scanning the methods;
  `ReceptorScan` calls `ReceptorSignature.classify()` for each method.

## Plan: four PRs

Each PR bumps the version once; PRs touching the same files are stacked.

### PR 1. Deprecated signal types are model errors (this branch, targets `master`)

- New `DeprecatedResultError : ModelError` (Kotlin, `io.spine.server.model`), with
  the companion holding `replacements: Map<String, String>`, from the qualified name of
  each deprecated type to its replacement.
- Public `deprecatedResult(method: String, type: String, noun: MethodNoun = JAVA): String`
  in `DeprecatedResults.kt`, taking the
  method reference ready for the text and the qualified name of the deprecated type; it
  requires `type` to be a key of `replacements`. Gives the sample texts of the issue:
  ``The method `com.acme.TaskProcess.on(TaskDone)` returns the deprecated
  `io.spine.server.model.Nothing`. Please use `io.spine.server.event.NoReaction` instead.``
  A Kotlin function is called a "function", as `unsupportedReceptor()` does (`MethodNoun`).
- `ReceptorSignature.matches()` checks the generic return type of an annotated method,
  walking its type arguments (`Just<…>`, `Optional<…>`, `Iterable<…>`, tuples, `Either`s,
  wildcard bounds), and throws `DeprecatedResultError` for the first deprecated type found.
  It runs before the criteria, so the error is not mixed with `SignatureMismatchException`.
- Remove both deprecated types from `MethodResult.IGNORED_MESSAGES`, `Nothing` from
  `Element`, `Just.nothing`, `Just.nothing()`, and the `NoReaction` alias with `EventExts.kt`.
  The proto message types stay.
- Tests (Kotest): a new `DeprecatedResultSpec` with fixtures for `@React` returning
  `Nothing`, `Just<Nothing>`, `Optional<Nothing>`, `Iterable<Nothing>`, a tuple with
  `Nothing`, and `@Command` reacting to an event returning the deprecated `DoNothing`,
  each in Java and in Kotlin (the noun); and the message function alone.

### PR 2. Static receptors and property accessors (targets `master`)

- Public `staticReceptor(…)` and `accessorReceptor(…)` in `MisplacedReceptors.kt`, both
  taking strings like `unsupportedReceptor()`.
- `checkReceptorPlacement()` reports a static method with a receptor annotation, including
  the static copy of a `@JvmStatic` companion function, reported against the enclosing
  handler class, and a method which the Kotlin metadata tells is a property accessor
  (`kotlin.reflect.jvm.kotlinProperty` lookup over the declaring class' properties).
  Both go into `MisplacedReceptorError`, so all problems of a class are reported at once.
- Extend `ReceptorPlacementSpec` and `MisplacedReceptorsSpec`; Kotlin fixtures get
  `@Suppress("MisplacedReceptor")` where the Compiler check would fail the build.

### PR 3. Signature rules as public data (stacked on PR 1)

- A public Kotlin description of each receptor kind which uses no reflection: the allowed
  parameter lists, return types, ignored results, and allowed `Throwable`, as qualified
  class names and roles, one constant per annotation, two for `@Command`
  (substituting a command, reacting to an event), in the companions of the signature types.
- `AllowedParams`, `ReturnTypes`, `allowedThrowable()` and `mayReturnIgnored()` of each
  `ReceptorSignature` subclass are derived from that data, so the rules live in one place.
- The existing signature tests must pass unchanged; a new spec checks the data itself.

### PR 4. Shared messages (stacked on PR 3)

- Public functions taking method and class references as strings for the texts of
  `MatchCriterion` (return type, parameters, access modifier, prohibited exception),
  `SignatureMismatch.formatMsg()`, `DuplicateReceptorError`, `HandlerFieldFilterClashError`,
  and `AbstractReceptor.checkNotFiltered()`; the runtime calls them, so the texts stay the same.
- Specs pin each text once.

### Done

- Build (`./gradlew build`) passes for each PR; version bumped per `bump-version`.
- PRs link core-jvm-compiler#148; the published snapshot versions are reported to the
  session which started this work.
