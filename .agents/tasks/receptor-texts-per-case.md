---
slug: receptor-texts-per-case
branch: claude/receptor-texts-for-compiler
owner: claude
status: in-review
started: 2026-12-14
---

## Goal

Replace the two generic texts of core-jvm#1807, `duplicateReceptors` and `filteredReceptor`,
with one text per case, which the owner chose case by case. The runtime and the CoreJvm
Compiler (core-jvm-compiler#152) emit the same texts, so they stay public string-only
functions in `SignatureTexts.kt`. The version stays `2.0.0-SNAPSHOT.990`: it is not published,
so the API this PR adds can still change.

## The texts (wording fixed by the owner)

Every text names the class by its qualified name, then lists **all** the methods, one per line,
as `name(SimpleParamTypes)`. Message types use simple names.

1. Command receptors (`@Assign`, `@Command` on a command), same command type:
   ```
   The class `com.acme.TaskAggregate` has more than one `@Assign` method for the command `StartTask`:
    - `handle(StartTask)`
    - `start(StartTask, CommandContext)`
   A class can have only one `@Assign` method for a command. Keep one of these methods.
   ```
2. Event receptors (`@React`, `@Subscribe`, `@Command` on an event), same event type, none filtered:
   ```
   The class `com.acme.TaskView` has more than one `@Subscribe` method for the event `TaskDone`:
    - `on(TaskDone)`
    - `update(TaskDone, EventContext)`
   An event can reach only one `@Subscribe` method of a class. Keep one of these methods,
   or filter the event in each of them by the same field and a different value:
   `@Where(field = "...", equals = "...")`.
   ```
3. Event receptors filtered by the same field and an equal value (`"1"` and `"+1"` included):
   ```
   The class `com.acme.Counter` has more than one `@React` method for the event `Int32Imported`
   filtered by the same value of `value`:
    - `on1(Int32Imported)` with `@Where(field = "value", equals = "1")`
    - `onOne(Int32Imported)` with `@Where(field = "value", equals = "+1")`
   These filters accept the same events, and an event can reach only one `@React` method
   of a class. Keep one of these methods, or give each of them a different value.
   ```
4. State subscribers, same state type:
   ```
   The class `com.acme.Dashboard` has more than one `@Subscribe` method for the state `Task`:
    - `on(Task)`
    - `refresh(Task, EventContext)`
   A class can have only one subscriber to an entity state. Keep one of these methods.
   ```
5. Rejection receptors without the rejected command, same rejection type:
   ```
   The class `com.acme.TaskWatch` has more than one `@React` method for the rejection `TaskNotFound`:
    - `on(TaskNotFound)`
    - `log(TaskNotFound, CommandContext)`
   A rejection can reach only one `@React` method of a class, and a `CommandContext` parameter
   does not make methods different. Keep one of these methods, or add the rejected command
   as the second parameter so that each method takes the rejections of a different command:
   `on(TaskNotFound, StartTask)` or `on(TaskNotFound, StartTask, CommandContext)`.
   ```
6. Rejection receptors with the same rejection type and the same rejected command:
   ```
   The class `com.acme.TaskWatch` has more than one `@React` method for the rejection `TaskNotFound`
   of the command `StartTask`:
    - `on(TaskNotFound, StartTask)`
    - `log(TaskNotFound, StartTask, CommandContext)`
   A class can have only one `@React` method for the rejections of a command.
   Keep one of these methods.
   ```
7. `@Where` on a command receptor:
   ```
   The class `com.acme.TaskAggregate` has an `@Assign` method for the command `StartTask`
   filtered with `@Where`:
    - `handle(StartTask)` with `@Where(field = "priority", equals = "HIGH")`
   A command has only one receptor, so it cannot be filtered. Remove `@Where` from this method.
   ```
8. `@Where` on a state subscriber:
   ```
   The class `com.acme.Dashboard` has a `@Subscribe` method for the state `Task`
   filtered with `@Where`:
    - `on(Task)` with `@Where(field = "status", equals = "DONE")`
   A subscriber to an entity state receives every change of the state, so it cannot filter it.
   Remove `@Where` from this method.
   ```

## Plan

### 1. Text API (`SignatureTexts.kt`)
One public function per text, taking strings only, so the compiler can call them:

| Case | Function |
|---|---|
| 1 | `duplicateCommandReceptors(cls, annotation, command, methods: List<String>)` |
| 2 | `duplicateEventReceptors(cls, annotation, event, methods: List<String>)` |
| 3 | `duplicateFilterValues(cls, annotation, event, field, methods: Map<String, String>)` — method → `equals` as written |
| 4 | `duplicateStateSubscribers(cls, state, methods: List<String>)` |
| 5 | `duplicateRejectionReceptors(cls, annotation, rejection, methods: List<String>)` |
| 6 | `duplicateRejectionCommandReceptors(cls, annotation, rejection, command, methods: List<String>)` |
| 7 | `filteredCommandReceptor(cls, annotation, command, method, field, value)` |
| 8 | `filteredStateSubscriber(cls, state, method, field, value)` |

Each requires at least two methods (cases 1–6), like `signatureMismatch` requires an issue.
Removed, all added by this PR and never published: `duplicateReceptors`, `filteredReceptor`,
`UnfilteredReceptorKind`.

### 2. Runtime
- `MethodExts.kt`: add `Method.shortReference()` → `name(SimpleParamTypes)`, reusing the unmangling
  of `reference()`.
- `ReceptorScan`: collect every receptor per `DispatchKey` during the scan; after it, throw for the
  first key with more than one receptor, listing all of them sorted by `shortReference()`, so the
  text does not depend on the order reflection returns methods in. The filter-clash check stays
  in the scan, so it still wins when both problems exist.
- `DuplicateReceptorError(Class, List<Receptor>, Class<Annotation>)` replaces both constructors
  (the unused `Collection` one included) and picks the text:
  command receptor → 1; `StateSubscriberMethod` → 4; rejection taking the command → 6;
  rejection with a filter or event with a filter → 3; rejection without a filter → 5; otherwise → 2.
  A filtered rejection uses text 3, where "event" stays true of a rejection.
- `AbstractReceptor.checkNotFiltered`: takes the text to report instead of the kind.
  `CommandReceptor` and `StateSubscriberMethod` read the field and value of `@Where` as written
  and build texts 7 and 8. The annotation of text 7 is `@Assign` or `@Command`, read from the method.

### 3. Tests
- `SignatureTextsSpec`: one test per function, expecting the texts above word for word; a test that
  a text with fewer than two methods is refused.
- Runtime: one assertion of the whole message per case. Existing fixtures cover 1
  (`DuplicateCommandHandlers`, `ModelTestEnv.FaultyCommander`), 3 (`DupEventFilterValue`,
  `DuplicateValueSubscription`), 7 and 8 (`FilterSpec` fixtures). New Kotlin fixtures for 2, 4, 5
  and 6, with `@Suppress("DuplicateReceptor")`; one of them has three methods, to show that all are
  listed.
- Update `ReceptorMapTest`, `FilterSpec`, `ModelClassValueSpec` to the new texts.

### 4. Finish
- `./gradlew build dokkaGenerate`; reviewers per `/pre-pr`; push; refresh `pre-pr.ok`.
- Update the PR description: the API section names the new functions.
- Hand the API to the compiler session through the shared notes; core-jvm-compiler#152 switches
  to the new functions there. This repository does not touch the compiler.

## Open points
- The compiler lists methods in source order, the runtime sorts them by name. The texts match
  per method set, not per order. Sorting in the compiler too would make them identical.
