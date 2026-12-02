---
name: system-event-stores-not-kept
description: "No users keep the event stores of System contexts, so a System event that nothing emits is removed, not kept as `deprecated` for wire compatibility"
metadata:
  type: project
  since: 2026-12-02
---

No users of the framework keep the event stores of System contexts. A System event
(`spine.system.server`) that nothing emits any more is removed outright, together with its
emitter; it is not kept as `deprecated` "for wire compatibility".

**Why:** 2026-12-02, issue #1762: `EventImported` and `AggregateHistoryCorrupted` had been
kept since the event-sourcing cutover only so that stored System events would still parse.
With no such stores to read, they were removed, along with `InboxLabel.IMPORT_EVENT`, which
nothing had produced since event import was dropped.

**How to apply:** when a System event loses its last emitter, delete the message and its
handlers in the same change. Removing an enum value still needs the column check of
[[enum-columns-stored-by-ordinal]]. Records that users do keep (entity states, aggregate
journals, inboxes in flight) are a different matter: check how they are stored first.
