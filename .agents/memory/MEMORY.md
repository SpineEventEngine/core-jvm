# Team Memory Index

Shared memory for agents and developers working in this repository.
Each entry is a memory file with YAML frontmatter and a body. Types: `feedback`, `project`, `user`, `reference`.

- [Proto Builder DSL Policy in Tests](feedback_proto_builder_dsl.md) — Use Kotlin DSL for `.build()` only; plain Java chains for `.buildPartial()`; never use `.apply {}` with proto builders
- [`@NonValidated` on `buildPartial()` stubs](feedback_non_validated_annotation.md) — Annotate every function return type that returns a `buildPartial()` proto with `@NonValidated`
- [No `@Nullable` on locals](feedback_no_nullable_on_locals.md) — the annotation does not apply to local variables (nullness is flow-inferred); keep it on parameters, returns, and fields — and never "restore" one removed from a local
- [Proportionate API docs](feedback_proportionate_api_docs.md) — don't document failure modes with no consequence; a caveat must never outweigh the method's contract. Failing loudly on a config error is correct behavior, not a defect needing a disclaimer
- [which-fixer applied](which-fixer-applied.md) — bulk sweep done; skill now runs in incremental mode
- [Java→Kotlin visibility traps](java-to-kotlin-visibility-traps.md) — protected/package-private mapping, `@JvmName` for Java callers, `HasVersionColumn.getVersion()` clash (both `Has*Column` markers removed 2026-07-20)
- [KDoc tag descriptions: sentence case](feedback_kdoc_tag_descriptions_sentence_case.md) — `@param I The type...`; don't carry lowercase over from legacy Javadoc
- [Document `internal` members](feedback_document_internal_members.md) — every Kotlin `internal` method gets KDoc; project convention
- [No Javadoc/KDoc-only imports](feedback_no_javadoc_only_imports.md) — qualify the link (`{@link fqName shortName}` / `[shortName][fqName]`) instead of importing a type used only by a doc comment
- [No `@Internal` API in public docs](feedback_no_internal_api_in_public_docs.md) — don't link or even name `@Internal` API in docs users read, including the nested types of an `@Internal` class and its own Javadoc, and Protobuf types under `(internal_all)`/`(internal_type)`; describe the behavior in prose
- [No server internals in client docs](feedback_no_server_internals_in_client_docs.md) — docs of `Status`, `ErrorCase`, client services and handlers say what the client gets, never where/how the server keeps error details (security)
- [New proto types: which file](feedback_proto_one_message_per_file.md) — framework conventions outweigh "one message per file": new commands, events, rejections, queries go into the existing conventional files; for other types the product owner decides
- [`@Serial` on `serialVersionUID`](feedback_serial_annotation.md) — every new exception type annotates its `serialVersionUID` with `@Serial` (`java.io.Serial`); in Kotlin, a `private const val` in the companion object
- [New code in Kotlin](feedback_new_code_in_kotlin.md) — every new class is Kotlin (`jvm-project.md`), even in a mostly-Java package; an `internal class` with public members serves same-package Java callers without `@JvmName`
- [Kotlin over the storage SPI: two traps](kotlin-storage-spi-interop-traps.md) — `ExtractId` method refs fail under K2 (use a lambda + `requireNotNull`); proto-DSL builder properties shadow outer-receiver members and top-level names, not parameters
- [Delivery order is eventual](feedback_delivery_order_is_eventual.md) — cross-node reordering is by design (no global consensus protocol); don't "fix" `Delivery`/`InboxStorage` page reading for it; never build delivery tests on same-timestamp (frozen-clock) messages
- [System events are synchronous in tests](system-events-synchronous-in-tests.md) — production posts them in parallel; enable parallel posting (a holding executor) to test delivery and catch-up races; probe races with a watchdog
- [No SCREAMING names for mutable static fields](feedback_no_screaming_mutable_static_fields.md) — an `AtomicLong`/map/set in a `static final` field is not a constant: `lowerCamelCase` (e.g. `testContextCounter`); no lint rule asks otherwise
- [No subtype docs in a super-type](feedback_no_subtype_docs_in_supertype.md) — a super-type's docs never mention a sub-interface, its members, or subtype-only cases (hierarchy violation); document them on the subtype
- [No restating the System context](feedback_no_restating_system_context.md) — docs of `spine.system.server` types never explain that System events/records stay on the server or keep all details; say what the field holds
- [Docs cover only their own scope](feedback_doc_only_own_scope.md) — no restating what a field's type implies; no notes on what an element does NOT do or on other parts of the system
- [Filters are an anti-corruption layer](feedback_filters_are_anti_corruption_layer.md) — bus filters only validate messages before posting; no permissions or business rules in filters (`deny()` was removed for this); `Error` is technical, not domain
- [`@VisibleForTesting` meaning](feedback_visible_for_testing_meaning.md) — marks code more visible than production needs because tests ALSO call it; production callers are expected — never remove it for that reason
- [`Exceptions.new…Exception()` throws](spine-exceptions-new-throws.md) — the `base` helpers throw what they build; use them only after `throw`, never to pass an exception to a handler
- [Enum columns are stored by `ordinal()`](enum-columns-stored-by-ordinal.md) — `jdbc-storage` and `gcloud-jvm` do so; removing a Protobuf enum value from the middle shifts the stored values even if its number is reserved
- [Kotlin preconditions, not Guava's](feedback_kotlin_preconditions_over_guava.md) — `require`/`check`/`requireNotNull`/`checkNotNull`, even when converting Java that used `Preconditions`; Kotlin's parameter check still gives Java callers NPE
- [Logging level shortcuts](feedback_logging_level_shortcuts.md) — Kotlin in a `WithLogging` class writes `atDebug.log { … }`, never `logger.atDebug()`; Java keeps `logger().atDebug()`
- [System event stores are not kept](system-event-stores-not-kept.md) — no users keep the event stores of System contexts; remove a System event that nothing emits instead of keeping it `deprecated` for wire compatibility
