---
slug: silence-test-fixture-warnings
branch: claude/amazing-robinson-26e10b
owner: claude
status: in-review
started: 2026-12-22
---

# Remove the warnings from the `core-jvm` publishing build

## Context

The `Publish` run 51101125738 prints 37 compile-time warnings, all from test code of `:server`.
PR builds hide most of them: Gradle takes the tasks from the build cache, and a cached task
prints nothing. A local build with `--no-build-cache` gives exactly the same 37, so the result
can be verified before the merge.

| Source                               | Count | Cause                                     |
|--------------------------------------|------:|-------------------------------------------|
| Spine Compiler, `(entity).visibility`|     8 | fixtures use the deprecated option        |
| KSP receptor check                   |    20 | receptors with non-recommended modifiers  |
| Kotlin compiler                      |     7 | 6 final upper bounds, 1 invisible type    |
| Error Prone                          |     2 | `EffectivelyPrivate`, `ObjectToString`    |

**No new suppression is needed.** The deprecated option can go away, and the KSP check already
honors `ReceptorRules.SUPPRESSION_ID` (`"ReceptorSignature"`) for warnings, not only for errors.
So nothing changes in `core-jvm-compiler`.

## Changes (all in `:server`)

### 1. Drop the deprecated visibility (8)

Base already tests every rule of the deprecated option (`DescriptorExtsSpec` in
`base-libraries`), so no coverage is lost.

- `visibility_guard_test.proto`: remove `FULL` and `SUBSCRIBE`; keep `(entity).kind`.
- `hidden_participant.proto`: replace `NONE` with `option (internal_type) = true;`.
  Update the comment in `AbstractSubscriberTest` that mentions `NONE`.
- `project.proto`: remove `FULL` from `BankAccount`, which already has `(internal_type)`,
  and the comment about precedence.
- `visibility_test.proto`: remove `QUERY` from `AccountDetails`. Delete `UserActivity`,
  `LastSeen`, and `UserSignIn`: they only illustrate deprecated levels, and nothing uses them.

### 2. Receptor access modifiers (20)

- Where the modifier is what the test checks, add
  `@SuppressWarnings(ReceptorRules.SUPPRESSION_ID)` (Kotlin: `@Suppress`) **at the method**,
  with the reason in a comment. A suppression at the class would also hide real signature errors.
  Files: `ValidAssignee`, both `ValidCommander`s, `ValidReactor`, `ValidSubscriber`,
  `RougeProtectedSubscriber`, `Processes.kt`, `KotlinSignatureSpec.kt`.
- `ValidAssigneeTwoParams`, `ValidAssigneeOneParamReturnsList`: `public` is accidental there.
  Make `handleTest()` package-private, as in `ValidAssigneeOneParam`.
- Fix a slip found on the way: `protectedHandler()` in `reaction/ValidCommander` and in
  `ValidSubscriber` is declared `private`, so the `protected` case is not tested. Make both
  `protected`.

### 3. Kotlin compiler (7)

- `GenericReceptors.kt`, `DeprecatedResults.kt`: add `"FINAL_UPPER_BOUND"` to the suppressions.
  The bounded type parameter is what these fixtures are about.
- `PackedTypeFormsSpec`: the type returned by `find()` is the `private` class
  `Given.ProjectAggregate`. Make the class package-private, like its repository, and drop
  the suppressions this makes redundant.

### 4. Error Prone (2)

- `PrivateJavaClass`: suppress `EffectivelyPrivate`; a public method of a private class is the
  tested case (`AccessModifierSpec`).
- `DelegatingEventDispatcherTest`: suppress `ObjectToString`; the default string form is
  the expected identity.

### 5. The "remote debug: false" line

`server/build.gradle.kts` prints it in every build. Print it only when the debug is enabled.

## Not included

- Gradle's "Deprecated features" note. One cause is reported at the call of
  `KoverConfig.applyTo(rootProject)` in `build.gradle.kts` (`Configuration.setVisible`),
  the others are `Project.getProperties` and `ReportingExtension.file`. Our build scripts
  have no direct calls to these, so they seem to come from applied plugins.
- Warnings logged at runtime by tests in CI. The publishing build does not run tests.

## Verification

1. `./gradlew clean testClasses testFixturesClasses --no-build-cache`: expect no `w:`,
   `warning:`, or `[ksp]` lines (37 now).
2. `./gradlew check dokkaGenerate`: all tests pass; compare the number of `:server` tests.
3. Reviews by `spine-code-review` and `kotlin-engineer`.

## Added on 2026-12-22: local dependencies

The local Spine dependencies move to the latest versions, `2.0.0-M1` where it is published.
Gradle treats `2.0.0-SNAPSHOT.x` as newer than `2.0.0-M1`, so `build.gradle.kts` and
`module.gradle.kts` force all the ToolBase artifacts which the Compiler plugins request.
