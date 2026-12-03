---
slug: remove-unused-test-fixtures
branch: claude/issue-1762-unused-test-fixtures
owner: claude
status: in-progress
started: 2026-12-02
---

## Goal

The second of two PRs for issue #1762: remove the unused declarations of
`server/src/testFixtures` that the issue lists. Test fixtures only, `.880` -> `.881`.

## Context

- Stacked on the first PR (`remove-unused-production-code.md`); the branch starts from its
  head once that PR is open.
- The fixtures are published as `io.spine:server-test-fixtures`. gcloud-jvm, jdbc-storage,
  and delivery depend on them. jdbc-storage's `IdColumnTestEnv` uses `StringProjection` and
  `TimestampIdAggregate` (`spine/test/shared_types.proto`), so both stay. gcloud-jvm and
  delivery use none of the listed declarations; no other repository imports these protos.
- #1769 edits some of the same proto files (`aggregate/project.proto`,
  `aggregate/query/media.proto`, …). Conflicts land here if #1769 changes them again.
- Rechecked 2026-12-02: all 92 declarations are still unused in this repository; the
  remaining hits are their own constructors, doc examples, or fields of other removed types.
- testFixtures are outside the Codecov `src/main` paths: no coverage effect.

## Plan

- [x] 1. Java and Kotlin: `StorageRecords`, `EngineRepository`, `AnotherProjectAggregate`,
  `ProjectCreationRepository`, `ProjectRemovalProcman`, `GivenLifecycleFlags`, and
  `CountingContext.ABOUT`.
- [x] 2. Protobuf: the 83 messages and enums of the issue's list, without
  `StringProjection` and `TimestampIdAggregate`. Seven files empty out and go:
  `bus/stock/rejections.proto`, `commandservice/events.proto`, `event/rejections.proto`,
  `integration/integration_rejections.proto`, `model/external/events.proto`,
  `projection/commands.proto`, `reflect/field_test.proto`. Drop imports left unused
  (ten, three of them `google/protobuf` ones: protoc's unused-import warnings do not reach
  the Gradle log, so check by hand).
- [x] 3. Verify: `./gradlew clean build dokkaGenerate` (proto change); grep that no removed
  name is left.
- [x] 4. Bump `.880` -> `.881`; commit the reports.
- [ ] 5. `/pre-pr`; open the PR against the first PR's branch. "Part of #1762".
- [ ] Delete this file on merge.

## Log

- 2026-12-02 — drafted with the first PR's plan.
- 2026-12-03 — steps 1-2 committed. The only remaining mention of a removed name is
  `ProjectCompleted` in `{@literal}` samples of `Command.java` and `React.java`.
- 2026-12-03 — `clean build dokkaGenerate` green; test counts as in the first PR
  (server 2770).
- 2026-12-03 — bumped to `.881`, reports committed. Pre-PR reviewers: three missed
  `google/protobuf` imports dropped; doc fixes in `command/commands.proto` and
  `CountingContext.kt` (owner: fix first); copyright headers of the touched files stamped.
