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

import com.google.protobuf.Message
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.spine.server.stand.given.NoteRecorder
import io.spine.server.stand.given.readSideFilter
import io.spine.test.stand.BoardPage
import io.spine.test.stand.Note
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import com.google.protobuf.Any as AnyProto

@DisplayName("`ReadSideFilter` should")
internal class ReadSideFilterSpec {

    @Test
    fun `know the class of its messages from its type argument`() {
        NoteRecorder().messageClass shouldBe Note::class.java
        readSideFilter<BoardPage> { page, _ -> page }.messageClass shouldBe BoardPage::class.java
    }

    @Test
    fun `know the class of its messages through a chain of subclasses`() {
        DerivedNoteFilter().messageClass shouldBe Note::class.java
    }

    @Test
    fun `handle only the messages that a read returns, unless told otherwise`() {
        NoteRecorder().nested shouldBe false
        NoteRecorder(nested = true).nested shouldBe true
    }

    @Test
    fun `refuse a class that does not name a class of messages`() {
        val thrown = shouldThrow<IllegalStateException> { GenericFilter<Note>() }

        thrown.message shouldContain GenericFilter::class.java.name
    }

    @Test
    fun `name a nested class that it refuses`() {
        val thrown = shouldThrow<IllegalStateException> { Nested<Note>() }

        thrown.message shouldContain "`io.spine.server.stand.ReadSideFilterSpec.Nested`"
    }

    @Test
    fun `refuse to handle 'Any'`() {
        shouldThrow<IllegalStateException> {
            readSideFilter<AnyProto> { any, _ -> any }
        }
    }

    /**
     * A nested filter that does not tell the type of its messages.
     */
    private class Nested<M : Message> : ReadSideFilter<M>() {
        override fun filter(message: M, context: ReadSideContext): M = message
    }
}

/**
 * A base for filters of notes, which names the type argument for its subclasses.
 */
private abstract class NoteFilter : ReadSideFilter<Note>()

private class DerivedNoteFilter : NoteFilter() {
    override fun filter(message: Note, context: ReadSideContext): Note = message
}

/**
 * A filter that leaves its type argument open, so the type of its messages is not known.
 */
private class GenericFilter<M : Message> : ReadSideFilter<M>() {
    override fun filter(message: M, context: ReadSideContext): M = message
}
