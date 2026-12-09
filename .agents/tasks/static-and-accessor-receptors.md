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

1. `MisplacedReceptors.kt`: public `staticReceptor()` and `accessorReceptor()`, taking
   references as strings, like `unsupportedReceptor()`. A new public enum
   `PropertyAccessor` names the accessor (getter or setter).
2. `ReceptorPlacement.kt`: report static receptors (including the static copies of
   `@JvmStatic` companion functions) and accessor receptors in `checkReceptorPlacement()`,
   after the unsupported-annotation check and before the inherited-receptor one.
   Accessors are told apart with the Kotlin metadata of the declaring class.
3. Tests: `MisplacedReceptorsSpec`, `ReceptorPlacementSpec`; Kotlin fixtures with
   `@Suppress("MisplacedReceptor")`, a Java fixture with a static receptor.
4. Bump the version, build, open a PR linking core-jvm-compiler#148.

## Done when

- `./gradlew build` passes; PR is open against `master`.
