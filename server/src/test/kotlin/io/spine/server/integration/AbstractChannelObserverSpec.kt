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

package io.spine.server.integration

import com.google.protobuf.Message
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldEndWith
import io.spine.core.BoundedContextNames
import io.spine.server.given.LogRecorder
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.util.logging.Level

@DisplayName("`AbstractChannelObserver` should name a nested class of messages")
internal class AbstractChannelObserverSpec {

    private interface NestedMessage : Message

    private class Observer : AbstractChannelObserver(
        BoundedContextNames.newName("AbstractChannelObserverSpec"),
        NestedMessage::class.java
    ) {
        override fun handle(message: ExternalMessage) = Unit
    }

    private val messageClass =
        "`io.spine.server.integration.AbstractChannelObserverSpec.NestedMessage`"

    @Test
    fun `when it is closed twice`() {
        val observer = Observer()
        observer.onCompleted()

        val error = shouldThrow<IllegalStateException> { observer.onCompleted() }

        error.message shouldBe "Observer of $messageClass is already closed."
    }

    @Test
    fun `when it gets an error after being closed`() {
        val observer = Observer()
        observer.onCompleted()

        LogRecorder(javaClass, Level.WARNING).use { log ->
            shouldThrow<IllegalStateException> {
                observer.onError(IllegalStateException("The channel is broken."))
            }

            log.messages.single() shouldContain
                    "Observer for $messageClass received an error despite being closed."
        }
    }

    @Test
    fun `when it gets an error`() {
        val error = shouldThrow<IllegalStateException> {
            Observer().onError(IllegalStateException("The channel is broken."))
        }

        error.message shouldEndWith "messages of the type $messageClass."
    }
}
