---
slug: remove-external-message-validation-error
branch: claude/github-issue-1764-1ee9b2
owner: claude
status: in-progress
started: 2026-12-01
---

## Goal

Remove `spine.server.integration.ExternalMessageValidationError` from `broker.proto`
(issue #1764). It is the last of the validation-error enums, after #1713 and #1761.

## Context

- The last user, `UnsupportedExternalMessageException`, was deleted in `419a37ec1f4`
  (2021-11-12). No Java, Kotlin, or `.proto` code in this repository refers to the enum.
- No `.proto` field has this type, so stored data and the messages sent over the
  transport are not affected.
- A code search over SpineEventEngine finds it only here and in spine-ts:
  `packages/proto/proto/spine/server/integration/broker.proto`,
  `packages/proto/test/index.test.ts`, `packages/proto/REFERENCE.md`, and
  `scripts/check-api-docs.mjs`. spine-ts drops its copy when it syncs with the JVM protos.

## Plan

- [x] `broker.proto`: remove the enum and its doc comment.
- [x] Verify with `./gradlew clean check dokkaGenerate`.
- [x] Merge `origin/master` (fast-forward to `9f0b99a8463`, #1765 at `.851`).
- [x] Bump the version as a breaking change: `.851` -> `.860` (the generated Java enum
      is public).
- [x] `./config/pull`; full `./gradlew build`; commit the dependency reports.
- [ ] Open the PR (`master`); delete this file on merge.

## Log

- 2026-12-01 — enum removed; no other references found.
- 2026-12-01 — `./gradlew clean check dokkaGenerate` green (core 170, client 206,
  server 2797 tests); no generated `ExternalMessageValidationError` class left.
- 2026-12-01 — merged `origin/master` (#1765, the fix of #1763).
- 2026-12-01 — bumped to `.860`. `./config/pull` changed only Base (`.466` -> `.465`,
  restored); the submodule pointers already matched master. `./gradlew clean build
  dokkaGenerate` green (core 170, client 206, server 2800 tests); reports committed.
