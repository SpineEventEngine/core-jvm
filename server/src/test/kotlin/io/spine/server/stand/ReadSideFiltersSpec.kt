/*
 * Copyright 2026 CodeMatters, Lda.
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file
 * except in compliance with the License. You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under
 * the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND,
 * either express or implied. See the License for the specific language governing permissions
 * and limitations under the License.
 */

package io.spine.server.stand

import com.google.protobuf.any
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.maps.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.spine.client.QueryResponse
import io.spine.client.entityStateWithVersion
import io.spine.client.queryResponse
import io.spine.core.BoundedContextNames
import io.spine.core.Responses
import io.spine.core.Versions
import io.spine.protobuf.AnyPacker
import io.spine.server.stand.given.NoteRecorder
import io.spine.server.stand.given.hidingAuthors
import io.spine.server.stand.given.noteOf
import io.spine.server.stand.given.readSideFilter
import io.spine.server.stand.given.removingNotes
import io.spine.server.stand.given.withoutAuthor
import io.spine.server.stand.given.withoutText
import io.spine.test.aggregate.AggProject
import io.spine.test.client.app.CountActiveUsers
import io.spine.test.stand.BoardPage
import io.spine.test.stand.BoardPage.ChoiceCase.CHOICE_NOT_SET
import io.spine.test.stand.BoardSection
import io.spine.test.stand.Note
import io.spine.test.stand.boardPage
import io.spine.test.stand.boardSection
import io.spine.test.stand.copy
import io.spine.testing.client.TestActorRequestFactory
import io.spine.type.UnknownTypeException
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import com.google.protobuf.Any as AnyProto

@DisplayName("`ReadSideFilters` should")
internal class ReadSideFiltersSpec {

    private val query = TestActorRequestFactory(javaClass).query().all(AggProject::class.java)
    private val operation = ReadSideOperation.QueryExecution(query)

    @Nested inner class
    `pass a message as it is` {

        @Test
        fun `if there are no filters`() {
            val filters = ReadSideFilters.none()
            val page = fullPage()

            filters.isEmpty shouldBe true
            filters.applyTo(page, operation) shouldBeSameInstanceAs page
            ReadSideFilters.of(emptyList()).isEmpty shouldBe true
        }

        @Test
        fun `if no filter handles its type or the types of the messages that it holds`() {
            val sections = readSideFilter<BoardSection>(nested = true) { _, _ -> null }
            val page = pageOf(noteOf("one"))

            filtersOf(sections).applyTo(page, operation) shouldBeSameInstanceAs page
        }

        @Test
        fun `if the filters change nothing in it and in the messages that it holds`() {
            val recorder = NoteRecorder(nested = true)
            val page = fullPage()

            filtersOf(recorder).applyTo(page, operation) shouldBeSameInstanceAs page
        }
    }

    @Nested inner class
    `for a message that a read returns` {

        @Test
        fun `run the filters of its type in the order of adding, each on the previous result`() {
            val first = readSideFilter<Note> { note, _ -> note.copy { text += "-first" } }
            val second = readSideFilter<Note> { note, _ -> note.copy { text += "-second" } }

            val result = filtersOf(first, second).applyTo(noteOf("note"), operation)

            (result as Note).text shouldBe "note-first-second"
        }

        @Test
        fun `remove the message when a filter returns 'null', calling no filter after it`() {
            val later = NoteRecorder()

            val result = filtersOf(removingNotes("secret"), later)
                .applyTo(noteOf("secret"), operation)

            result.shouldBeNull()
            later.notes.shouldBeEmpty()
        }

        @Test
        fun `call the filters that handle held messages too`() {
            val recorder = NoteRecorder(nested = true)
            val note = noteOf("returned")

            filtersOf(recorder).applyTo(note, operation)

            recorder.notes shouldContainExactly listOf(note)
        }

        @Test
        fun `tell the read, and no parent`() {
            val recorder = NoteRecorder()

            filtersOf(recorder).applyTo(noteOf("returned"), operation)

            val context = recorder.contexts.single()
            context.operation shouldBeSameInstanceAs operation
            context.actorContext shouldBe query.context
            context.producingContext.shouldBeNull()
            context.parent.shouldBeNull()
            context.field.shouldBeNull()
        }
    }

    @Nested inner class
    `for a message that another one holds` {

        @Test
        fun `call only the filters that handle held messages`() {
            val forReturned = NoteRecorder()
            val forHeld = NoteRecorder(nested = true)
            val held = noteOf("held")

            filtersOf(forReturned, forHeld).applyTo(pageOf(held), operation)

            forReturned.notes.shouldBeEmpty()
            forHeld.notes shouldContainExactly listOf(held)
        }

        @Test
        fun `clear the field of a removed message`() {
            val page = boardPage {
                title = "Page"
                featured = noteOf("secret")
            }

            val result = filtersOf(removingNotes("secret")).filtered(page)

            result.hasFeatured() shouldBe false
            result.title shouldBe "Page"
        }

        @Test
        fun `take a removed message out of a repeated field`() {
            val page = pageOf(noteOf("one"), noteOf("secret"), noteOf("three"))

            val result = filtersOf(removingNotes("secret")).filtered(page)

            result.notesList shouldContainExactly listOf(noteOf("one"), noteOf("three"))
        }

        @Test
        fun `remove the map entry of a removed message`() {
            val page = boardPage {
                pinned["welcome"] = noteOf("hello")
                pinned["staff"] = noteOf("secret")
                views["reader"] = 3
            }

            val result = filtersOf(removingNotes("secret")).filtered(page)

            result.pinnedMap shouldContainExactly mapOf("welcome" to noteOf("hello"))
            result.viewsMap shouldContainExactly mapOf("reader" to 3)
        }

        @Test
        fun `clear the 'oneof' that has a removed message`() {
            val page = boardPage { chosen = noteOf("secret") }

            val result = filtersOf(removingNotes("secret")).filtered(page)

            result.choiceCase shouldBe CHOICE_NOT_SET
        }

        @Test
        fun `put a changed message in place of the original one`() {
            val page = fullPage()

            val result = filtersOf(hidingAuthors()).filtered(page)

            result.featured shouldBe page.featured.withoutAuthor()
            result.notesList shouldContainExactly page.notesList.map { it.withoutAuthor() }
            result.pinnedMap shouldContainExactly
                    page.pinnedMap.mapValues { it.value.withoutAuthor() }
            result.chosen shouldBe page.chosen.withoutAuthor()
            result.section.notesList shouldContainExactly
                    page.section.notesList.map { it.withoutAuthor() }
            result.viewsMap shouldContainExactly page.viewsMap
        }

        @Test
        fun `filter the messages held on deeper levels`() {
            val page = boardPage {
                section = boardSection {
                    name = "Section"
                    notes.add(noteOf("secret"))
                    notes.add(noteOf("kept"))
                }
            }

            val result = filtersOf(removingNotes("secret")).filtered(page)

            result.section.notesList shouldContainExactly listOf(noteOf("kept"))
            result.section.name shouldBe "Section"
        }

        @Test
        fun `go through the fields by their numbers, the items by index, the entries by key`() {
            val recorder = NoteRecorder(nested = true)
            val page = boardPage {
                section = boardSection { notes.add(noteOf("in section")) }
                pinned["b"] = noteOf("pinned b")
                pinned["a"] = noteOf("pinned a")
                notes.add(noteOf("first"))
                notes.add(noteOf("second"))
                featured = noteOf("featured")
            }

            filtersOf(recorder).applyTo(page, operation)

            recorder.notes.map { it.text } shouldContainExactly listOf(
                "featured", "first", "second", "pinned a", "pinned b", "in section"
            )
            recorder.contexts.map { it.field.toString() } shouldContainExactly listOf(
                "featured", "notes[0]", "notes[1]", "pinned[a]", "pinned[b]", "notes[0]"
            )
        }

        @Test
        fun `tell the place of the message in its parent`() {
            val recorder = NoteRecorder(nested = true)
            val page = boardPage {
                featured = noteOf("featured")
                notes.add(noteOf("item"))
                pinned["key"] = noteOf("pinned")
            }

            filtersOf(recorder).applyTo(page, operation)

            recorder.contexts.map { it.field } shouldContainExactly listOf(
                ReadSideField("featured"),
                ReadSideField("notes", index = 0),
                ReadSideField("pinned", key = "key")
            )
            recorder.contexts.forEach { it.parent shouldBeSameInstanceAs page }
        }

        @Test
        fun `give the parent as its own filters left it, before its held messages change`() {
            val pages = readSideFilter<BoardPage> { page, _ -> page.copy { title = "Retitled" } }
            val recorder = NoteRecorder(nested = true)
            val page = pageOf(noteOf("secret"), noteOf("kept"))

            filtersOf(pages, removingNotes("secret"), recorder).applyTo(page, operation)

            val parent = recorder.contexts.single().parent as BoardPage
            parent.title shouldBe "Retitled"
            parent.notesList shouldContainExactly page.notesList
        }
    }

    @Nested inner class
    `for a message packed as 'Any'` {

        @Test
        fun `pack the changed message back, with the same type URL`() {
            val packed = AnyPacker.pack(noteOf("packed"))
            val page = boardPage { attachment = packed }

            val result = filtersOf(hidingAuthors()).filtered(page)

            result.attachment.typeUrl shouldBe packed.typeUrl
            AnyPacker.unpack(result.attachment) shouldBe noteOf("packed").withoutAuthor()
        }

        @Test
        fun `clear the field if the message is removed`() {
            val page = boardPage { attachment = AnyPacker.pack(noteOf("secret")) }

            val result = filtersOf(removingNotes("secret")).filtered(page)

            result.hasAttachment() shouldBe false
        }

        @Test
        fun `filter the messages that the packed one holds`() {
            val section = boardSection { notes.add(noteOf("secret")) }
            val page = boardPage { attachment = AnyPacker.pack(section) }

            val result = filtersOf(removingNotes("secret")).filtered(page)

            AnyPacker.unpack(result.attachment) shouldBe BoardSection.getDefaultInstance()
        }

        @Test
        fun `tell the place of the 'Any' as the place of the message`() {
            val recorder = NoteRecorder(nested = true)
            val page = boardPage { attachment = AnyPacker.pack(noteOf("packed")) }

            filtersOf(recorder).applyTo(page, operation)

            val context = recorder.contexts.single()
            context.field shouldBe ReadSideField("attachment")
            context.parent shouldBeSameInstanceAs page
        }

        @Test
        fun `fail on a type that is not known, if a filter handles held messages`() {
            val page = pageWithUnknownAttachment()

            shouldThrow<UnknownTypeException> {
                filtersOf(NoteRecorder(nested = true)).applyTo(page, operation)
            }
        }

        @Test
        fun `not look into it if no filter handles held messages`() {
            val page = pageWithUnknownAttachment()

            filtersOf(NoteRecorder()).applyTo(page, operation) shouldBeSameInstanceAs page
        }

        @Test
        fun `skip an 'Any' that packs nothing`() {
            val page = boardPage { attachment = AnyProto.getDefaultInstance() }

            filtersOf(NoteRecorder(nested = true))
                .applyTo(page, operation) shouldBeSameInstanceAs page
        }

        private fun pageWithUnknownAttachment(): BoardPage = boardPage {
            attachment = packedUnknown()
        }
    }

    @Nested inner class
    `for a returned message packed as 'Any'` {

        @Test
        fun `give the 'Any' with the changed message, and the same type URL`() {
            val packed = AnyPacker.pack(noteOf("returned"))

            val result = filtersOf(hidingAuthors()).applyToPacked(packed, operation)

            result.shouldNotBeNull().typeUrl shouldBe packed.typeUrl
            AnyPacker.unpack(result) shouldBe noteOf("returned").withoutAuthor()
        }

        @Test
        fun `give 'null' if a filter removes the message`() {
            val packed = AnyPacker.pack(noteOf("secret"))

            filtersOf(removingNotes("secret")).applyToPacked(packed, operation).shouldBeNull()
        }

        @Test
        fun `give the same 'Any' if the filters change nothing`() {
            val packed = AnyPacker.pack(noteOf("returned"))

            filtersOf(NoteRecorder())
                .applyToPacked(packed, operation) shouldBeSameInstanceAs packed
        }

        @Test
        fun `not unpack a message whose type no filter handles`() {
            val unknown = packedUnknown()

            filtersOf(NoteRecorder())
                .applyToPacked(unknown, operation) shouldBeSameInstanceAs unknown
        }

        @Test
        fun `unpack a message of any type if a filter handles held messages`() {
            shouldThrow<UnknownTypeException> {
                filtersOf(NoteRecorder(nested = true)).applyToPacked(packedUnknown(), operation)
            }
        }
    }

    @Nested inner class
    `for a message that the reader gets beside the returned one` {

        private val holder = boardPage { title = "Holder" }
        private val place = ReadSideField("section")

        @Test
        fun `call only the filters that handle held messages`() {
            val forReturned = NoteRecorder()
            val forHeld = NoteRecorder(nested = true)
            val note = noteOf("beside")

            filtersOf(forReturned, forHeld).applyToHeld(note, holder, place, operation)

            forReturned.notes.shouldBeEmpty()
            forHeld.notes shouldContainExactly listOf(note)
        }

        @Test
        fun `filter the messages that it holds`() {
            val section = boardSection {
                notes.add(noteOf("secret"))
                notes.add(noteOf("kept"))
            }

            val result = filtersOf(removingNotes("secret"))
                .applyToHeld(section, holder, place, operation)

            result.shouldNotBeNull().notesList shouldContainExactly listOf(noteOf("kept"))
        }

        @Test
        fun `give 'null' if a filter removes it`() {
            filtersOf(removingNotes("secret"))
                .applyToHeld(noteOf("secret"), holder, place, operation)
                .shouldBeNull()
        }

        @Test
        fun `give the same message if no filter handles held messages`() {
            val note = noteOf("beside")

            filtersOf(removingNotes("beside", nested = false))
                .applyToHeld(note, holder, place, operation) shouldBeSameInstanceAs note
        }

        @Test
        fun `tell the given parent and the given place`() {
            val recorder = NoteRecorder(nested = true)

            filtersOf(recorder).applyToHeld(noteOf("beside"), holder, place, operation)

            val context = recorder.contexts.single()
            context.parent shouldBeSameInstanceAs holder
            context.field shouldBe place
        }
    }

    @Test
    fun `not validate the message that a filter returns`() {
        val withoutText = readSideFilter<Note>(nested = true) { note, _ -> note.withoutText() }

        val result = filtersOf(withoutText).filtered(pageOf(noteOf("one")))

        result.notesList.single().text shouldBe ""
    }

    @Test
    fun `tell which filter failed, and on which type`() {
        val failure = IllegalArgumentException("The filter fails on purpose.")
        val failing = readSideFilter<Note>(nested = true) { _, _ -> throw failure }

        val thrown = shouldThrow<IllegalStateException> {
            filtersOf(failing).applyTo(pageOf(noteOf("one")), operation)
        }

        thrown.message shouldContain failing.javaClass.name
        thrown.message shouldContain "spine.test.stand.Note"
        thrown.cause shouldBeSameInstanceAs failure
    }

    @Test
    fun `name a nested class of the failed filter`() {
        val thrown = shouldThrow<IllegalStateException> {
            filtersOf(FailingFilter()).applyTo(noteOf("one"), operation)
        }

        thrown.message shouldContain
                "`io.spine.server.stand.ReadSideFiltersSpec.FailingFilter` failed"
    }

    @Test
    fun `keep the thread interrupted if a filter was interrupted`() {
        val interrupted = readSideFilter<Note> { _, _ -> throw InterruptedException("Stop.") }

        val thrown = shouldThrow<IllegalStateException> {
            filtersOf(interrupted).applyTo(noteOf("one"), operation)
        }

        // `Thread.interrupted()` also clears the flag, for the tests that run on this thread.
        Thread.interrupted() shouldBe true
        thrown.message shouldContain interrupted.javaClass.name
    }

    @Nested inner class
    `given the filters of two places` {

        private val context = BoundedContextNames.newName("Boards")

        @Test
        fun `apply the filters of the second place to what the first one returned`() {
            val ofContext = filtersOf(hidingAuthors(nested = false))
            val ofApplication = NoteRecorder()

            ofContext.then(filtersOf(ofApplication)).applyTo(noteOf("note"), operation)

            ofApplication.notes shouldContainExactly listOf(noteOf("note").withoutAuthor())
        }

        @Test
        fun `not call the filters of the second place for a message that the first one removed`() {
            val ofApplication = NoteRecorder()

            val result = filtersOf(removingNotes("secret"))
                .then(filtersOf(ofApplication))
                .applyTo(noteOf("secret"), operation)

            result.shouldBeNull()
            ofApplication.notes.shouldBeEmpty()
        }

        @Test
        fun `pass a message beside the returned one through the filters of both places`() {
            val ofApplication = NoteRecorder(nested = true)
            val holder = boardPage { title = "Holder" }

            filtersOf(hidingAuthors())
                .then(filtersOf(ofApplication))
                .applyToHeld(noteOf("beside"), holder, ReadSideField("featured"), operation)

            ofApplication.notes shouldContainExactly listOf(noteOf("beside").withoutAuthor())
        }

        @Test
        fun `tell the context that supplies the messages`() {
            val recorder = NoteRecorder(nested = true)

            filtersOf(recorder).producedBy(context).applyTo(pageOf(noteOf("one")), operation)

            recorder.contexts.single().producingContext shouldBe context
        }

        @Test
        fun `stay the same when joined with no filters`() {
            val filters = filtersOf(NoteRecorder())
            val none = ReadSideFilters.none()

            filters.then(none) shouldBeSameInstanceAs filters
            none.then(filters) shouldBeSameInstanceAs filters
            none.producedBy(context) shouldBeSameInstanceAs none
        }
    }

    @Nested inner class
    `for a response to a query` {

        @Test
        fun `leave out the removed states, and replace the changed ones`() {
            val filters = filtersOf(removingNotes("secret"), hidingAuthors())
            val response = responseOf(noteOf("one"), noteOf("secret"), noteOf("three"))

            val result = filters.applyToStates(response, query)

            result.messageList.map { AnyPacker.unpack(it.state) } shouldContainExactly listOf(
                noteOf("one").withoutAuthor(), noteOf("three").withoutAuthor()
            )
            result.messageList.map { it.version.number } shouldContainExactly listOf(1, 3)
            result.response shouldBe response.response
        }

        @Test
        fun `return the same response if the filters change nothing`() {
            val response = responseOf(noteOf("one"), noteOf("two"))

            filtersOf(NoteRecorder()).applyToStates(response, query) shouldBeSameInstanceAs response
            ReadSideFilters.none().applyToStates(response, query) shouldBeSameInstanceAs response
        }

        @Test
        fun `tell the filters the query`() {
            val recorder = NoteRecorder()

            filtersOf(recorder).applyToStates(responseOf(noteOf("one")), query)

            val read = recorder.contexts.single().operation as ReadSideOperation.QueryExecution
            read.query shouldBe query
        }

        @Test
        fun `tell the filters no Application Query for a query of a client`() {
            val recorder = NoteRecorder()

            filtersOf(recorder).applyToStates(responseOf(noteOf("one")), query)

            recorder.contexts.single().enclosingAppQuery.shouldBeNull()
        }

        @Test
        fun `tell the filters the Application Query whose handler runs the query`() {
            val recorder = NoteRecorder(nested = true)
            val appQuery = TestActorRequestFactory(javaClass).query()
                .appQuery(CountActiveUsers.Query.getDefaultInstance())
            val page = boardPage {
                title = "Page"
                notes.add(noteOf("held"))
            }
            val response = queryResponse {
                response = Responses.ok()
                message.add(entityStateWithVersion {
                    state = AnyPacker.pack(page)
                    version = Versions.newVersion(1, query.context.timestamp)
                })
            }

            filtersOf(recorder).applyToStates(response, query, appQuery)

            val context = recorder.contexts.single()
            context.enclosingAppQuery shouldBe appQuery
            val read = context.operation as ReadSideOperation.QueryExecution
            read.query shouldBe query
            read.enclosingAppQuery shouldBe appQuery
        }

        /**
         * Creates the response with the given notes as entity states of the versions
         * one, two, and so on.
         */
        private fun responseOf(vararg notes: Note): QueryResponse {
            val states = notes.mapIndexed { index, note ->
                entityStateWithVersion {
                    state = AnyPacker.pack(note)
                    version = Versions.newVersion(index + 1, query.context.timestamp)
                }
            }
            return queryResponse {
                response = Responses.ok()
                message.addAll(states)
            }
        }
    }

    private fun filtersOf(vararg filters: ReadSideFilter<*>): ReadSideFilters =
        ReadSideFilters.of(filters.toList())

    /**
     * Applies the filters to the given page, which they must not remove.
     */
    private fun ReadSideFilters.filtered(page: BoardPage): BoardPage =
        applyTo(page, operation).shouldNotBeNull() as BoardPage

    private class FailingFilter : ReadSideFilter<Note>() {
        override fun filter(message: Note, context: ReadSideContext): Note =
            error("The filter fails on purpose.")
    }
}

/**
 * Creates a page that holds the given notes in its repeated field.
 */
private fun pageOf(vararg notes: Note): BoardPage = boardPage {
    title = "Page"
    this.notes.addAll(notes.toList())
}

/**
 * Creates a page that holds a note in a field of every kind.
 */
private fun fullPage(): BoardPage = boardPage {
    title = "Full page"
    featured = noteOf("featured")
    notes.add(noteOf("first"))
    notes.add(noteOf("second"))
    pinned["welcome"] = noteOf("pinned")
    chosen = noteOf("chosen")
    views["reader"] = 3
    section = boardSection { notes.add(noteOf("in section")) }
}

/**
 * Creates an `Any` that names a type which is not known, so that it cannot be unpacked.
 */
private fun packedUnknown(): AnyProto =
    any { typeUrl = "type.spine.io/spine.test.stand.NoSuchType" }
