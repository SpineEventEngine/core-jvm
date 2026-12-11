---
slug: static-and-accessor-receptors
branch: claude/static-accessor-receptors
owner: claude
status: in-progress
started: 2026-12-09
---

## Goal

Deliverable 2 of the core-jvm part of SpineEventEngine/core-jvm-compiler#148: reject
receptor annotations put on static methods and on Kotlin property accessors, at runtime
and with messages the CoreJvm Compiler can reuse.

## Context

- Issue: https://github.com/SpineEventEngine/core-jvm-compiler/issues/148, sections
  "Property accessors", "Static methods", "Dependencies → 1. core-jvm".
- The deprecated `Nothing`/`DoNothing` work goes in another branch
  (`claude/receptor-signature-checks-af5516`); this branch does not touch
  `ReceptorSignature`, `MethodResult`, `Element`, `Just`, `EventExts`.

## Plan

1. `MisplacedReceptorAnnotations.kt`: public `receptorAnnotationOnStatic()` and
   `receptorAnnotationOnAccessor()`, taking references as strings, like
   `unsupportedReceptorAnnotation()`. A new public enum
   `PropertyAccessor` names the accessor (getter or setter).
2. `ReceptorPlacement.kt`: report static receptors (including the static copies of
   `@JvmStatic` companion functions) and accessor receptors in `checkReceptorPlacement()`,
   after the unsupported-annotation check and before the inherited-receptor one.
   Accessors are told apart with the Kotlin metadata of the declaring class.
3. Tests: `MisplacedReceptorAnnotationsSpec`, `ReceptorPlacementSpec`; Kotlin fixtures with
   suppressions of the check, a Java fixture with a static receptor.
4. Rename the API after the annotation, not the receptor, since a misplaced annotation
   makes no receptor: `MisplacedReceptorError` → `MisplacedReceptorAnnotationError`,
   `unsupportedReceptor()` → `unsupportedReceptorAnnotation()`, `inheritedReceptor()` →
   `inheritedReceptorAnnotation()`, file facade `MisplacedReceptors` →
   `MisplacedReceptorAnnotations`, suppression ID `"MisplacedReceptor"` →
   `"MisplacedReceptorAnnotation"`.
   - The CoreJvm Compiler inlines the ID, a `const`, from the CoreJvm it is built with.
     While this repository built with a compiler checking for `"MisplacedReceptor"`,
     the test fixtures listed both IDs. The legacy ID was dropped from them on
     adopting CoreJvm Compiler `2.0.0-SNAPSHOT.128`, built with the new ID.
5. Bump the version, build, open a PR linking core-jvm-compiler#148.

## Done when

- `./gradlew build` passes; PR is open against `master`.
