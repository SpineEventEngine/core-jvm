---
name: feedback-proto-one-message-per-file
description: The conventions of the framework outweigh the "one message per file" recommendation of Google — new commands, events, rejections, and queries go into the existing files with the conventional names; the file of another new type is discussed with the product owner
metadata:
  type: feedback
---

Commands, events, rejections, and queries are gathered in the files with
the conventional names: `commands.proto`, `events.proto`, `rejections.proto`,
and `queries.proto`, also with a prefix, as in `entity_log_events.proto`.
The framework requires this. A new type of these kinds goes into the existing
file of its kind.

For a new Protobuf type of another kind, discuss with the product owner which
file it goes to.

"One message per file" is a recommendation of Google. Do not follow it
blindly: the conventions of the framework have much more weight.

**Why:** Product owner (2026-12-04): "Commands, events, rejections, and now
queries are GATHERED in corresponding files with conventional names. New such
types should go into existing files. There should be a reason for segregating
such types gathering them by common interface or visibility or other
meaningful reasons. But this is a separate design decision." About
the other types: "The rule should be relaxed and where Protobuf types go
should be discussed." And about the recommendation: "One message per file is
recommended by Google, but we should not follow this recommendation blindly.
We have our conventions in the framework that have much more weight than
'standard' recommendations from Google."

This memory used to state "one message per file" as a strict rule. It came
from a remark of the product owner (2026-07-08, deciding where
`EntityEventHistory` lives): "Google Protobuf authors recommend to have one
message per file (which we don't follow yet). This makes the refactoring of
proto types easier." Because of the strict wording, on 2026-12-04 an agent
moved the new event `AppQueryExecutionFailed` out of
`spine/server/app/events.proto`. The move was reverted.

**How to apply:**
- A new command, event, rejection, or query goes into the existing file of
  its kind: `AppQueryExecutionFailed` is in `spine/server/app/events.proto`,
  with the other events of the application log.
- A separate file for some of such types needs a reason, such as a common
  interface or the same visibility of the types gathered in it. This is
  a design decision of its own. Propose it to the product owner; do not make
  it as a part of another change.
- For a type of another kind, name the proposed file in the plan, so that
  the product owner decides on it. An earlier decision, as an example:
  `EntityEventHistory` and its record pair are in
  `spine/server/entity/event_history.proto`, not in `entity.proto`.
- Do not reorganize existing multi-message files as a side effect — legacy
  layout changes are a task of their own.
