---
name: feedback-logging-level-shortcuts
description: Kotlin code in a `WithLogging` class logs through the level shortcut properties (`atDebug.log { … }`), never `logger.atDebug()`
metadata:
  type: feedback
  since: 2026-12-09
---

Kotlin code in a class that implements `io.spine.logging.WithLogging` starts a log statement
with the level shortcut property of the interface: `atDebug.log { … }`,
`atError.withCause(e).log { … }`. It does not write `logger.atDebug()` or
`logger().atDebug()`. Through another `WithLogging` instance, the same holds:
`logging.atError`, not `logging.logger.atError()`.

**Why:** the owner asked for it while reviewing PR #1785: the shortcuts read better in
Kotlin. Spine Logging added them for this (`WithLogging.atError` … `atFinest`).

**How to apply:** use the shortcut in every new or touched Kotlin log statement. Java code
keeps `logger().atDebug()`, since a shortcut reaches Java only as `getAtDebug()`. A class
that does not implement `WithLogging`, such as one with a `loggerFor(…)` logger in its
companion, keeps `logger.atDebug()`.
