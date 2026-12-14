---
slug: reject-abstract-receptors
branch: claude/reject-abstract-receptors-678230
owner: claude
status: in-progress
started: 2026-12-14
---

## Goal

Resolve https://github.com/SpineEventEngine/core-jvm/issues/1804: a receptor annotation on
a method of an abstract class or an interface in the hierarchy of a handler class is an error,
whether the handler class overrides the method or not.

## Context

- The runtime calls only the receptors declared in the concrete handler class
  (`ReceptorScan` reads `getDeclaredMethods()`).
- `@ContractFor(handler = …)` is how a supertype fixes the signature of the receptors of
  its subclasses.
- The CoreJvm Compiler (`core-jvm-compiler`, PR 151) reuses the text once a server
  version with it is published.

## Plan

1. `MisplacedReceptorAnnotations.kt`: public `receptorAnnotationInAbstractType()`, next to
   `inheritedReceptorAnnotation()`. A new public enum `AbstractTypeKind` names the kind of
   the supertype (abstract class or interface).
2. `ReceptorPlacement.kt`: report the methods of abstract supertypes before the rule for
   the receptors inherited from concrete superclasses, which stays as it is.
3. Docs: the rules in `Receptors`, the receptor annotations, `@ContractFor`.
4. Migration: `SingleCommandAssignee.handle` keeps only `@ContractFor`. Test fixtures:
   the bases that test overriding become concrete `open` classes; the contract fixtures
   keep only `@ContractFor`.
5. Tests: abstract, `open`, and `final` methods of an abstract class, overridden or not;
   Kotlin and Java interfaces; a method with both `@ContractFor` and a receptor annotation;
   a generic receptor of a concrete superclass.
6. Bump the version (breaking).

## Verification

- `./gradlew build`, then the pre-PR checks.
