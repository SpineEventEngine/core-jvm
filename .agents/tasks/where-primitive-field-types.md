---
slug: where-primitive-field-types
branch: claude/funny-ishizaka-556f64
owner: claude
status: in-progress
started: 2026-12-01
---

## Goal

A `@Where` filter on a field of a primitive scalar type (`int32`, `int64`, `uint32`, `bool`, …)
must not fail when the model class is built.

## Context

Found while fixing #1763: a projection with
`@Where(field = "value", equals = "1")` on an `int32` field fails at model build with
`MissingStringifierException: No stringifier registered for the type: int`.
No GitHub issue tracks it; the PR is the record.

- `ArgumentFilter.createFilter(Method, String, String)` asks `Field.findType(paramType)` for
  the field type and passes it to `Stringifiers.fromString(value, fieldType)`.
- `Field.findType()` (base) maps scalar fields through `ScalarType.javaType()`, which gives the
  primitive classes: `int`, `long`, `boolean`, `float`, `double`.
- `StringifierRegistry` (base) registers `Boolean`, `Integer`, `Long`, `String`, `Timestamp`,
  and `Duration` by default, keyed by the boxed class. It finds enums and messages without
  registration. It has nothing for `Float`, `Double`, or `ByteString`.
- `Field.valueIn(message)`, used by `ArgumentFilter.test()`, gives boxed values (`Integer`,
  `Long`, `Boolean`, …), so the parsed value must be the boxed type to be `equals()` to it.
- Three Java tests hide the bug by registering `Stringifiers.forInteger()` for `Integer.TYPE`
  in `@BeforeAll`: `ReceptorScanTest`, `ReceptorMapTest`, and `ProjectionClassTest`. The
  registry is a JVM-wide singleton, so any other test that ran after them got the
  registration too.
- The Javadoc of `HandlerFieldFilterClashError` shows `int32` and `bool` filters, which fail
  today.

Reproduced by the new `ArgumentFilterSpec` before the fix: see "Findings".

## Findings

`ArgumentFilterSpec` run against unchanged production code: 10 tests, 7 failed.

| `@Where` on                         | Result before the fix                                |
|-------------------------------------|------------------------------------------------------|
| `int32`, `uint32`, nested `int32`   | `MissingStringifierException` for `int`              |
| `int64`                             | `MissingStringifierException` for `long`             |
| `bool`                              | `MissingStringifierException` for `boolean`          |
| `float`, `double`                   | `MissingStringifierException` for `float`, `double`  |
| `string`, enum, message             | Pass                                                 |

## Decision

Box the field type with Guava `Primitives.wrap()` in `ArgumentFilter` before asking the
registry. This fixes all integer and `bool` fields, top-level and nested.

`float` and `double` fields needed a stringifier for `Float` or `Double`, which `base` did not
register. SpineEventEngine/base-libraries#974 added default ones in Base `2.0.0-SNAPSHOT.467`;
this PR moves to that version and also resolves SpineEventEngine/core-jvm#1766.

A Codex review on #1768 asked to look up a stringifier registered for the primitive type first,
so that applications that registered one under `float.class` keep working. With the `Float` and
`Double` defaults in `base`, such a registration is no longer needed, and the boxed defaults
parse the same values, so the lookup stays boxed only.

Not in scope:

- `bytes` fields: no stringifier for `ByteString`; not requested.
- A `uint32` value above `Integer.MAX_VALUE` must be written as the signed `int`
  (`IntegerStringifier` parses a signed value), the same as Protobuf gives it in Java.

## Plan

- [x] Test fixtures: `field_values_events.proto` (`FieldValuesRecorded`: integer, `bool`,
      `float`, `double`, `string`, enum, and nested message fields) and `FieldValueFilters.kt`
      (a `@Where` method per field).
- [x] `ArgumentFilterSpec`: each type parses to the boxed value and `test()` accepts the
      equal value and rejects another. No case expects `MissingStringifierException`: that
      would pin a bug (review, 2026-12-01).
- [x] `ArgumentFilter`: wrap the primitive type before `fromString()`.
- [x] Remove the `Integer.TYPE` registration from `ReceptorScanTest`, `ReceptorMapTest`, and
      `ProjectionClassTest`. No other registration stands in for a missing default.
- [x] Bump `version.gradle.kts` to `.852` (`.851` is taken by the #1763 branch), then to
      `.861`: #1767 takes `.860` and is to be merged first.
- [x] Base `2.0.0-SNAPSHOT.467` for the `Float` and `Double` stringifiers (#1766).
- [x] Reviewers `spine-code-review`, `kotlin-engineer`, `review-docs` (before the
      `float`/`double` changes).
- [x] GitHub issue: none filed for this bug (decided 2026-12-01); the PR describes it.
- [x] Follow-ups filed 2026-12-01: SpineEventEngine/base-libraries#974 (fixed) and
      SpineEventEngine/core-jvm#1766 (resolved here).

## Verification

- `./gradlew build dokkaGenerate` green (2026-12-01): `:server:test` ran 2807 tests;
  `ArgumentFilterSpec` 10/10; `ReceptorMapTest`, `ReceptorScanTest`, `ProjectionClassTest`
  pass without the `Integer.TYPE` registration.
- `:server:detektTestFixtures`: no finding in `FieldValueFilters.kt` (the task fails on
  generated code and three older findings in other files).
- Reviewers: `spine-code-review` and `kotlin-engineer` approved; `review-docs` had nits only.
  Applied: block bodies for `@Test` functions, function references via `javaMethod` instead
  of method names, imports grouped in the proto.
- Removing the fixture's `Companion` crashed Kotlin incremental compilation of the test
  sources once; `:server:compileTestKotlin --rerun` fixed it.
