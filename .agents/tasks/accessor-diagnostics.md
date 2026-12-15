---
slug: accessor-diagnostics
branch: claude/accessor-diagnostics-2eb3d4
owner: claude
status: in-progress
started: 2026-12-15
---

## Goal

Make the runtime check of receptor placement report nothing else for an accessor of a Kotlin
property than that property accessors cannot be receptors, once per receptor annotation.

## Context

- The CoreJvm Compiler does so at compile time since
  [core-jvm-compiler#154][compiler-pr]. The other texts suggest
  that an accessor could be a receptor without the problem they describe.
- The compiler calls the functions of `MisplacedReceptorAnnotations.kt` and
  `PropertyAccessor`, so their signatures and texts stay as they are.

## Plan

1. `ReceptorPlacement.kt`: check for an accessor first, and report each receptor
   annotation it has. Keep the order of the other rules.
2. `MethodExts.kt`: recognize the `static` accessors generated in the enclosing class for
   `@JvmStatic` properties of a companion object. Name the property through the companion.
3. `MisplacedReceptorAnnotationError.kt`: count methods, not problems, in the heading.
4. `AccessorReceptorSpec`: an accessor with several annotations, with an unsupported one,
   and static accessors.
5. Update the KDoc of `Receptors` and `checkReceptorPlacement()`.

## Done when

- The new tests fail without the fix and pass with it; `./gradlew build dokkaGenerate`
  passes; the PR is open against `master`.

[compiler-pr]: https://github.com/SpineEventEngine/core-jvm-compiler/pull/154
