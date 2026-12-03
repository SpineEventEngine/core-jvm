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

package io.spine.server.stand.given

import com.google.protobuf.Message
import io.spine.server.stand.ReadSideContext
import io.spine.server.stand.ReadSideFilter
import io.spine.test.stand.Note
import io.spine.test.stand.copy
import io.spine.test.stand.note
import io.spine.validation.NonValidated

/**
 * Creates a read-side filter of the messages of the type [M] that does what the given
 * function does.
 *
 * The filter is an anonymous class of the call site, so it names [M] as its type argument.
 *
 * @param nested Tells if the filter also handles the messages that other messages hold.
 * @param body The function that tells in which form a message reaches the reader.
 */
internal inline fun <reified M : Message> readSideFilter(
    nested: Boolean = false,
    crossinline body: (message: M, context: ReadSideContext) -> M?
): ReadSideFilter<M> = object : ReadSideFilter<M>(nested) {
    override fun filter(message: M, context: ReadSideContext): M? = body(message, context)
}

/**
 * A read-side filter that remembers the messages it gets, with the contexts of the calls,
 * and passes the messages as they are.
 *
 * @param nested Tells if the filter also handles the notes that other messages hold.
 */
internal class NoteRecorder(nested: Boolean = false) : ReadSideFilter<Note>(nested) {

    private val recorded = mutableListOf<Pair<Note, ReadSideContext>>()

    /**
     * The notes that the filter got, in the order of the calls.
     */
    val notes: List<Note>
        get() = recorded.map { it.first }

    /**
     * The contexts of the calls, in the order of the calls.
     */
    val contexts: List<ReadSideContext>
        get() = recorded.map { it.second }

    override fun filter(message: Note, context: ReadSideContext): Note {
        recorded.add(message to context)
        return message
    }
}

/**
 * Creates a filter that removes the notes with the given text.
 */
internal fun removingNotes(text: String, nested: Boolean = true): ReadSideFilter<Note> =
    readSideFilter<Note>(nested) { note, _ -> if (note.text == text) null else note }

/**
 * Creates a filter that clears the author of every note.
 */
internal fun hidingAuthors(nested: Boolean = true): ReadSideFilter<Note> =
    readSideFilter<Note>(nested) { note, _ -> note.withoutAuthor() }

/**
 * Creates a note with the given text, written by the given author.
 */
internal fun noteOf(text: String, author: String = "Author of $text"): Note =
    note {
        this.text = text
        this.author = author
    }

/**
 * Obtains the copy of this note with no author.
 */
internal fun Note.withoutAuthor(): Note = copy { clearAuthor() }

/**
 * Obtains the copy of this note with no text, which the note requires.
 */
internal fun Note.withoutText(): @NonValidated Note =
    toBuilder()
        .clearText()
        .buildPartial()
