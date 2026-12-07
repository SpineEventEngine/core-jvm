---
slug: reject-subscribe-in-process-managers
branch: claude/reject-subscribe-in-procman-3cf975
owner: claude
status: in-progress
started: 2026-12-04
---

## Goal

Building the model of a handler class fails when the class has receptors it would never
call. Today the runtime ignores them without any signal. The error names the class and each
misplaced method, and tells what to do instead.

The rules and their texts live in one public API in `io.spine.server.model`: the `@Receptors`
annotation on the base classes of handlers, and the functions that describe misplaced
receptors. So the CoreJvm Compiler checks the same rules at compile time, with the same texts.
The runtime check covers code compiled without the compiler.

## Context

- Each handler kind reads only its own receptor annotations, and only in the methods the class
  declares itself: `ReceptorScan` reads `getDeclaredMethods()` of the class, of every access
  level. Everything else is dropped silently.
- Kinds (base classes do not derive from one another; `Async*` variants derive from them):

  | Kind             | Base class             | Reads                           |
  |------------------|------------------------|---------------------------------|
  | aggregate        | `Aggregate`            | `@Assign`, `@React`             |
  | process manager  | `ProcessManager`       | `@Assign`, `@React`, `@Command` |
  | projection       | `Projection`           | `@Subscribe`                    |
  | event reactor    | `AbstractEventReactor` | `@React`                        |
  | subscriber       | `AbstractSubscriber`   | `@Subscribe`                    |
  | assignee         | `AbstractAssignee`     | `@Assign`                       |
  | commander        | `AbstractCommander`    | `@Command`                      |

- Rules, for a handler class `C`: a method annotated with a receptor annotation is misplaced if
  (1) the kind does not read the annotation, wherever in the hierarchy the method is declared;
  or (2) a supertype declares it with an annotation the kind reads, and `C` declares no
  override with the same annotation (private and static methods are always reported).
  The hierarchy is `C`, its superclasses below the kind's base class, and the interfaces
  these implement, transitively. Overriding follows the JVM: the same name and the exact
  parameter types once the supertype's type variables are resolved (so generic contracts
  such as `SingleCommandAssignee` stay valid), a package-private method only from its own
  package, and transitively through a class in between.
- `CommanderClass.delegateFor()` builds a commander class for process managers, so the
  commander check runs only on the `asCommanderClass()` path.

## Plan

1. `HandlerKind` (public, Kotlin): the seven kinds, `reads()`, `unsupportedReceptor()`,
   `inheritedReceptor()`, `of()`, `receptorAnnotations`, `SUPPRESSION_ID = "MisplacedReceptor"`
   (honored only at compile time).
2. `ReceptorPlacement.checkReceptorPlacement(cls, kind)` (internal) walks the hierarchy and
   throws `MisplacedReceptorError` (public `ModelError`).
3. One call per model class: `AggregateClass`, `ProcessManagerClass`, `ProjectionClass`,
   `EventReactorClass`, `EventSubscriberClass`, `AssigneeClass`, `CommanderClass`.
4. Fixtures fixed earlier on this branch: `CommandDispatcherRegistryTestEnv.NoCommandsProcessManager`
   (`@Subscribe` → `@React`), `bc.given.ProjectProcessManager` (no-op `@Subscribe` removed).
5. Specs: `HandlerKindSpec`, `MisplacedReceptorSpec` (fixtures in `model/given/receptor/`,
   negative ones carry `@Suppress("MisplacedReceptor")`).

## Text changes against the plan

- The reason for an unread `@Assign` is "are not command assignees", not "do not handle
  commands": commanders handle commands with `@Command`, so the latter contradicted the hint.
- The reason for an unread `@React` is "do not react to events", not "do not react on events"
  (idiomatic; suggested by the compiler session, which pins the same text).
- The inherited-receptor advice is "Override the method in `C`, or move it there if it cannot
  be overridden, and annotate it with `@X`." (the owner's choice, 2026-12-04): the former
  "Override the method in `C` and annotate the override" could not be followed for a `final`
  (Kotlin's default), `private`, or `static` superclass method.
- The inherited-receptor text says "declared in a supertype of `C`", not "a superclass of",
  since interfaces are checked too (below).

## Interfaces (the owner's choice, 2026-12-04)

- Both rules apply to the methods (abstract, default, static, private) of the interfaces that
  `C` or its superclasses below the base class implement, directly or through other
  interfaces. Without this, an interface default method with a receptor annotation, a likely
  way around the new rejection of inherited receptors, would be silently dead.
- No interface declares a receptor in core-jvm, core-jvm-compiler, examples, delivery,
  chat-bot, gcloud-jvm, or jdbc-storage (5,377 files scanned).

## Review fixes

- Overrides match by the exact parameter types once the superclass type variables are
  resolved for the class (Guava `TypeToken`), so an overload with a narrower parameter no
  longer counts as an override.
- `receptors` and `receptorAnnotations` are immutable for Java callers too.
- Pre-PR review (2026-12-04): `reads()` is `internal`, as the public `receptors` answers
  the same question and the compiler iterates it for rule 2; the error text and
  the override matching share one `Method.plainName()`; `HandlerKindSpec` names
  the arguments of the texts.
- Copilot on PR #1780: names match exactly, not up to a `$` sign, which merged unrelated
  names and `internal` names of different modules. A `public` override of an `internal`
  method (`on` plus a bridge `on$module`) is recognized by the bridge with the exact name.
  A package-private method is overridden only from its own package, or through a class of
  that package which overrides it. Package-private methods need Java fixtures
  (`given/receptor/other/PackagePrivateReactors.java`): Kotlin has none.
- Copilot on PR #1780 (2026-12-07): the check skips only bridges, not every synthetic method,
  since the Kotlin compiler marks `@JvmSynthetic` functions as synthetic; so a misplaced
  receptor on such a function is rejected. A source name may have `$` signs too, so a bridge
  calls the method named by the longest part of its name before a `$` sign (`on$custom` plus
  a bridge `on$custom$module`).
- armiol on PR #1780 (2026-12-07): `plainName()` cut the last `$` sign and what followed
  from every name, so a misplaced Java method or `public` Kotlin function `on$custom` was
  reported as `on`. Now the suffix is dropped only when the Kotlin metadata confirms it:
  the function's name from `kotlinFunction`, plus a `$` sign, starts the method name.
  `kotlin-reflect` was already on the compile classpath. A name without a `$` sign skips
  the lookup, and the check builds the reference only for a misplaced receptor, since
  Kotlin reflection is slow and `internal` receptors are common. `MethodsSpec` covers a Java
  method (fixture in Java, since Kotlin classes carry metadata), a `public` and two
  `internal` functions. The owner found the name no longer "plain", so the function became
  the private `unmangledName()`: the Kotlin docs call that suffix name mangling.

## Receptors declared by handler base classes (done, 2026-12-07)

This replaces two earlier designs. First, an enum `HandlerKind` gathered what every handler
class can do. Then each model class declared its kind in a `@HandlerKind(name, baseClass,
receptors)` annotation. The owner wanted no annotations on model classes, and asked for
three changes:
- the receptor list goes to a `@Receptors` annotation on the handler base classes;
- the base class comes from a generic parameter, or else from a constructor parameter of
  `ModelClass`;
- the name is derived from the class name.

1. `@Receptors(vararg value)` (public, `RUNTIME`, `@Inherited`) is on `Aggregate`,
   `ProcessManager`, `Projection`, `AbstractEventReactor`, `AbstractSubscriber`,
   `AbstractAssignee` and `AbstractCommander`. Its companion holds `all` (the four receptor
   annotations). `SUPPRESSION_ID` is in the companion of `MisplacedReceptorError`: the owner
   moved it there, as it belongs to the diagnostics, not to the annotation (2026-12-07).
   The annotation's KDoc likewise keeps the rules and leaves the nouns and the wording to
   the diagnostics code. The nouns are in `MethodNoun` (see "Nouns").
2. The base class of a handler class is its nearest class, starting with itself, which
   declares `@Receptors`. The generic parameter does not work here:
   - `EventReactorClass`, `EventSubscriberClass` and `CommanderClass` are bounded by
     the interfaces `EventReactor`, `EventSubscriber` and `Commander`;
   - `ProcessManager` implements `EventReactor` and `Commander`, so the bounds would match
     process managers too.

   A constructor parameter would have to pass through `EntityClass`, `AssigneeEntityClass`
   and `AbstractCommandHandlingClass`. The commander delegate of a process manager would also
   still need a rule of its own. With the lookup from the handler class, the delegate finds
   `ProcessManager`, so it checks the process manager by its own rules.
3. `handlerClassNoun(baseClass)` (first named `kindName`) takes the simple name of the base
   class, drops a leading `Abstract`, splits it on the camel case (`camelCaseWords()`, now in
   `io.spine.string`), and lowercases it. Two names changed: "event subscriber" became
   "subscriber", and "command assignee" became "assignee".
4. The `ModelClass` constructor calls `checkReceptorPlacement(rawClass)`, with no overridable
   method called during construction. Every model class of a handler class checks it, the
   plain `EntityClass` included. The check is cheap: it reads only the methods declared below
   the base class.
5. The compiler walks the superclasses of a class for `@Receptors` the same way, from source,
   so core-jvm keeps no list of kinds.
6. The Javadoc of the seven model classes stays as on `master`. A paragraph that listed the
   receptors of each would repeat `@Receptors` on its base class, so the owner had them
   removed (2026-12-07).

## Names without "kind" (the owner's choice, 2026-12-07)

With `HandlerKind` gone, the owner asked to drop "kind" from the names, and chose to split
the file of the kind functions in two:
- `HandlerClasses.kt` (facade `HandlerClasses`): `handlerBaseClass()` (was
  `kindBaseClass()`), `handlerClassNoun()` (was `kindName()`), `reads()`;
- `MisplacedReceptors.kt` (facade `MisplacedReceptors`): `unsupportedReceptor()`,
  `inheritedReceptor()`, and their hints.

The KDoc says "the base class lists" where it said "the kind reads". The specs follow
the files: `HandlerClassesSpec`, `MisplacedReceptorsSpec`, and `ReceptorPlacementSpec`
(was `MisplacedReceptorSpec`, renamed so that it is not one letter away from
`MisplacedReceptorsSpec`).

The owner then set the terminology: every kind of processing a message is "handling". So
the classes are handler classes, and the names say "handler" where they first said
"recepting" (`ReceptingClasses`, `receptingBaseClass()`, `receptingClassNoun()`). A receptor
stays the method which handles a message.

## Nouns (2026-12-04)

The texts call a method of Kotlin code a function. The public enum `MethodNoun` holds both
words, `JAVA` ("method") and `KOTLIN` ("function"), and tells the noun for a class:
`MethodNoun.of(cls)` answers `KOTLIN` for a class marked with `@kotlin.Metadata`. The `noun`
of the texts is a `MethodNoun`, `JAVA` by default, and its `toString()` gives the word. Each
item takes the noun of the declaring class, and the header of `MisplacedReceptorError` that of
the handler class. Before, the runtime said "method" even for Kotlin classes.

The owner asked to keep the words and the function that picks one in one class, as other
code may need them too (2026-12-07). An enum fits: the set is closed, so its entries are the
constants, and a caller can pass no other word. `of()` is public and `@JvmStatic`, as most
of `:server` is Java.

## Indefinite article in base-libraries (done, 2026-12-04)

`indefiniteArticle()` and `withIndefiniteArticle()` moved to `io.spine.string`
(SpineEventEngine/base-libraries#979, `2.0.0-SNAPSHOT.473`). core-jvm depends on `base` `.473`
and dropped its `internal` copy and the spec of it.

## Camel-case words in base-libraries (done, 2026-12-07)

The owner asked for `camelCaseWords()` in base-libraries. It moved to `io.spine.string`
(SpineEventEngine/base-libraries#980, `2.0.0-SNAPSHOT.474`). core-jvm depends on `base` `.474`
and dropped its `internal` copy and the spec of it.

## `@JvmSynthetic` receptors are called (the owner's choice, 2026-12-07)

A `@JvmSynthetic` receptor whose annotation the base class lists passed both rules, yet
`ReceptorScan` skipped it with every synthetic method, so it was dead. Of rejecting it with
a third rule or calling it, the owner chose calling it: the annotation hides a function from
Java code, not from the framework. `ReceptorScan` and the override matching of the check now
skip only bridges, as the check's scan of methods already did.

Of the 11,520 compiled classes of `server`, every synthetic method with a receptor annotation
is a bridge or a `@JvmSynthetic` fixture. A probe with a default parameter showed that Kotlin
does not copy annotations to the `$default` method it generates.

## Follow-ups

- core-jvm-compiler adopts `@Receptors` and the texts (both rules, the suppression); it builds
  against `2.0.0-SNAPSHOT.885` from Maven Local until core-jvm publishes.
- Dead `@React` methods in `InvalidCommander` / `InvalidSubscriber` (signature-test fixtures)
  will need the suppression or removal once core-jvm adopts that compiler.

## Verification

- [x] PM-only check: spec 6 of 6, 5 of 6 fail without the check; `./gradlew build dokkaGenerate`
  green, `:server:test` 2880 tests (2026-12-04, commit `fadaddd0d3a`).
- [x] `HandlerKindSpec` 13 of 13, `MisplacedReceptorSpec` 23 of 23. With the check turned off
  (before the review fixes), the 15 rejecting cases then present failed and the 4 accepting
  ones passed (2026-12-04).
- [x] `./gradlew build dokkaGenerate` green after the review fixes: `:server:test` 2910,
  `:server-testlib:test` 162, `:server-otel:test` 22, all passing; `:server:detekt` 0 findings
  (2026-12-04).
- [x] Interfaces: `MisplacedReceptorSpec` 26 of 26, `HandlerKindSpec` 13 of 13; without the
  interface walk, exactly the 2 interface rejection cases fail (2026-12-04).
- [x] `./gradlew build dokkaGenerate` green with interfaces: `:server:test` 2913,
  `:server-testlib:test` 162, `:server-otel:test` 22, all passing; detekt 0 findings. One
  earlier run failed a timing case of `InMemoryCatchUpTest` that passed on re-run (2026-12-04).
- [x] `2.0.0-SNAPSHOT.884` republished to Maven Local for the compiler session (20:54 WET).
- [x] Kinds in an annotation, the check in `ModelClass`, the nouns, and the article utility:
  `./gradlew build dokkaGenerate` green; `:server:test` 2926 (`HandlerKindSpec` 17,
  `MisplacedReceptorSpec` 30, `CharSequenceExtsSpec` 5), `:server-testlib:test` 162,
  `:server-otel:test` 22, all passing; detekt 0 findings (2026-12-04).
- [x] On `base` `.473`, without the `internal` copy: `./gradlew build dokkaGenerate` green;
  `:server:test` 2921, `:server-testlib:test` 162, `:server-otel:test` 22, all passing;
  the dependency reports change only in the `spine-base` version (2026-12-05).
- [x] After merging `master` (#1777 took `.884`) and re-bumping to `.885`: `./gradlew build
  dokkaGenerate` green; `:server:test` 2984, `:client:test` 208, `:core:test` 169,
  `:server-testlib:test` 162, `:server-otel:test` 22, all passing (2026-12-07).
- [x] `@Receptors` on the handler base classes, the kind found from the handler class:
  `HandlerKindsSpec` 20, `MisplacedReceptorSpec` 30, `CharSequenceExtsSpec` 6;
  `./gradlew build dokkaGenerate` green; `:server:test` 2993, `:client:test` 208,
  `:core:test` 169, `:server-testlib:test` 162, `:server-otel:test` 22, all passing;
  `:server:detekt` 0 findings (2026-12-07).
- [x] Copilot's `@JvmSynthetic` and `$`-name findings: the 2 new cases failed before the fix;
  `MisplacedReceptorSpec` 32, `HandlerKindsSpec` 20; `./gradlew build dokkaGenerate` green;
  `:server:test` 2995, `:client:test` 208, `:core:test` 169, `:server-testlib:test` 162,
  `:server-otel:test` 22, all passing; `:server:detekt` 0 findings (2026-12-07).
- [x] Names without "kind": `ReceptingClassesSpec` 9, `MisplacedReceptorsSpec` 11,
  `ReceptorPlacementSpec` 32, `CharSequenceExtsSpec` 6; `./gradlew build dokkaGenerate` green;
  `:server:test` 2995, `:client:test` 208, `:core:test` 169, `:server-testlib:test` 162,
  `:server-otel:test` 22, all passing; `:server:detekt` 0 findings (2026-12-07).
- [x] On `base` `.474`, without the `internal` `camelCaseWords()`: `./gradlew build
  dokkaGenerate` green; `:server:test` 2989 (the 6 tests of the dropped spec moved to `base`),
  `:client:test` 208, `:core:test` 169, `:server-testlib:test` 162, `:server-otel:test` 22,
  all passing; `:server:detekt` 0 findings; the dependency reports change only in
  the `base` version (2026-12-07).
- [x] `@JvmSynthetic` receptors called, the constants moved to `MisplacedReceptorError`, and
  "handler" names: `HandlerClassesSpec` 9, `MisplacedReceptorsSpec` 11,
  `ReceptorPlacementSpec` 34; `./gradlew build dokkaGenerate` green; `:server:test` 2991,
  `:client:test` 208, `:core:test` 169, `:server-testlib:test` 162, `:server-otel:test` 22,
  all passing; `:server:detekt` 0 findings (2026-12-07).
- [x] `MethodNoun` holds the nouns and `of()`: `MethodNounSpec` 3, `HandlerClassesSpec` 8,
  `MisplacedReceptorsSpec` 11, `ReceptorPlacementSpec` 34; `./gradlew build dokkaGenerate`
  green; `:server:test` 2993, `:client:test` 208, `:core:test` 169, `:server-testlib:test` 162,
  `:server-otel:test` 22, all passing; `:server:detekt` 0 findings (2026-12-07).
