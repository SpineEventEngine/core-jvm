---
name: feedback_kotlin_preconditions_over_guava
description: Kotlin code uses `require`/`check`/`requireNotNull`/`checkNotNull` from the standard library, never Guava's `Preconditions`, even when converting Java that used Guava
metadata:
  type: feedback
  since: 2026-12-09
---

Kotlin code checks its preconditions with the standard library: `require` and
`requireNotNull` for arguments, `check` and `checkNotNull` for state. It does not import
`com.google.common.base.Preconditions`, also when the Java code being converted used it.

**Why:** the owner asked for it while reviewing the plan of the `Stand` conversion
(issue #1776), which had kept Guava's `checkNotNull` and `checkState` to keep the exception
types.

**How to apply:** when converting Java, drop `checkNotNull(param)` on a non-null parameter:
Kotlin's own parameter check throws NPE to a Java caller, so `NullPointerTester` and
`assertNpe` still pass. `checkArgument` → `require` and `checkState` → `check` keep their
exception types. `checkNotNull` on a state value becomes `checkNotNull` (ISE) or
`requireNotNull` (IAE); it threw NPE before, so update a test that expects NPE from it.

Related: [[java-to-kotlin-visibility-traps]]
