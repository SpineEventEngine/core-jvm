---
slug: receptor-rules-enum
branch: claude/receptor-rules-enum (stacked on `claude/receptor-suppression-ids`, PR #1802)
owner: claude
status: in-progress
started: 2026-12-11
---

## Goal

`ReceptorRules` and `ParamsRule` imitate enums: a private or internal constructor, and a
fixed set of instances in companion properties with `SCREAMING_SNAKE_CASE` names.
The style guide prefers `lowerCamelCase` for such properties. The owner chose to make
the types real enums instead, so the upper-case names are legitimate enum entries.

## Findings

- Java call sites (`AssigneeSignature`, `CommandSubstituteSignature`,
  `CommandReactionSignature`, `EventReactorSignature`, `SubscriberSignature`,
  `CommandAcceptingSignature`, `EventAcceptingMethodParams`, `StateSubscriberSpec`) read
  `ReceptorRules.ASSIGN` and `ParamsRule.COMMAND`. Enum entries keep these names and stay
  static fields, so these call sites do not change.
- The CoreJvm Compiler (PR #151 branch) uses `ReceptorRules.of`, `ignoredResults`,
  `SUPPRESSION_ID` and the properties of the rules. It uses neither `all` nor the
  `ParamsRule` constructor, so it compiles against the enums unchanged.
- Kotlin imports `ParamsRule.Companion.COMMAND` become `ParamsRule.COMMAND`.
- `ReceptorRulesSpec` builds an ad-hoc `ParamsRule(...)` to test the default of
  `requiresEntityOption`. It cannot do so with an enum.

## Plan

1. `ReceptorRules` → `public enum class ReceptorRules(...)` with the entries `ASSIGN`,
   `COMMAND_SUBSTITUTE`, `COMMAND_REACTION`, `REACT`, `SUBSCRIBE`.
   - Keep the properties, `@Immutable`, and the custom `toString()`.
   - The companion keeps `SUPPRESSION_ID`, `ignoredResults` and `of(...)`.
   - Remove `all`; callers use `entries`.
   - Carry the KDoc of each instance over to its entry.
2. `ParamsRule` → `public enum class ParamsRule(...)` with its nine entries.
   - Keep `matches(...)` and the lazy matchers. The private `ParamRule` values become
     file-level: a companion is uninitialized while the entries are built.
   - `requiresEntityOption` keeps its default; only the entity-state entries set it.
   - `ParamRule` takes `match` before `type`, so a rule reads `ParamRule(IMPLEMENTING, …)`.
   - `ParamRule` (one parameter) stays a data class: it is a value, not a closed set.
3. Update the KDoc of both types: "the constants of the companion object" becomes
   "the entries".
4. Specs: `ReceptorRulesSpec` uses `entries`. The test of the default of
   `requiresEntityOption` changes to assert that only `STATE` and
   `STATE_AND_EVENT_CONTEXT` require the option.
5. Version: breaking (removes `ReceptorRules.all`, the `ParamsRule` constructor,
   `copy` and `componentN`) → `2.0.0-SNAPSHOT.970`.
6. `./gradlew build`, `dokkaGenerate`, `publishToMavenLocal`.
7. Tell the compiler session (core-jvm-compiler PR #151) the new version so it rebuilds.

## Open

- PR #1802 is not pushed yet. This branch can only open as a PR stacked on it after
  #1802 is pushed.
