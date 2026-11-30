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

import com.google.protobuf.Any
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.string.shouldContain
import io.spine.core.Ack
import io.spine.core.BoundedContextNames.newName
import io.spine.server.transport.ChannelId
import io.spine.server.transport.Publisher
import io.spine.server.transport.TransportFactory
import io.spine.server.transport.memory.InMemoryTransportFactory
import io.spine.server.type.given.GivenEvent
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit.SECONDS
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`ThirdPartyPublisher` should")
internal class ThirdPartyPublisherSpec {

    private val transport = InMemoryTransportFactory.newInstance()

    @AfterEach
    fun closeTransport() {
        transport.close()
    }

    @Test
    fun `refuse to publish once closed, naming its context`() {
        val publisher = ThirdPartyPublisher(newName(CALENDAR), transport)
        publisher.close()

        val error = shouldThrow<IllegalStateException> {
            publisher.publish(GivenEvent.arbitrary())
        }

        error.message shouldContain CALENDAR
    }

    @Test
    fun `do nothing when closed again`() {
        val publisher = ThirdPartyPublisher(newName(CALENDAR), transport)
        publisher.close()

        shouldNotThrowAny {
            publisher.close()
        }
        publisher.isOpen.shouldBeFalse()
    }

    @Test
    fun `close once the events being published are passed to the transport`() {
        val blocking = BlockingTransport(transport)
        val publisher = ThirdPartyPublisher(newName(CALENDAR), blocking)
        val published = AtomicReference<Result<Unit>>()
        val publishing = thread {
            published.set(runCatching { publisher.publish(GivenEvent.arbitrary()) })
        }
        blocking.entered.await(TIMEOUT, SECONDS).shouldBeTrue()

        val closing = thread { publisher.close() }
        closing.join(WAIT_MILLIS)

        closing.isAlive.shouldBeTrue()
        blocking.release.countDown()
        closing.join()
        publishing.join()
        published.get().isSuccess.shouldBeTrue()
        publisher.isOpen.shouldBeFalse()
    }

    @Test
    fun `close while it publishes an event on the same thread`() {
        val closing = ClosingTransport(transport)
        val publisher = ThirdPartyPublisher(newName(CALENDAR), closing)
        closing.publisher = publisher

        val publishing = thread { publisher.publish(GivenEvent.arbitrary()) }
        publishing.join(SECONDS.toMillis(TIMEOUT))

        publishing.isAlive.shouldBeFalse()
        publisher.isOpen.shouldBeFalse()
    }

    /**
     * A transport whose publishers close the given [publisher] before publishing a message,
     * as a receiver that closes the third-party context while taking its event would.
     */
    private class ClosingTransport(
        private val delegate: TransportFactory
    ) : TransportFactory by delegate {

        /**
         * The publisher to close.
         */
        @Volatile
        var publisher: ThirdPartyPublisher? = null

        override fun createPublisher(id: ChannelId): Publisher {
            val channel = delegate.createPublisher(id)
            return object : Publisher by channel {
                override fun publish(id: Any, message: ExternalMessage): Ack {
                    publisher?.close()
                    return channel.publish(id, message)
                }
            }
        }
    }

    /**
     * A transport whose publishers wait for the [release] before publishing a message.
     */
    private class BlockingTransport(
        private val delegate: TransportFactory
    ) : TransportFactory by delegate {

        /**
         * Counted down when a publisher starts publishing a message.
         */
        val entered = CountDownLatch(1)

        /**
         * Lets the publishers publish the messages.
         */
        val release = CountDownLatch(1)

        override fun createPublisher(id: ChannelId): Publisher {
            val publisher = delegate.createPublisher(id)
            return object : Publisher by publisher {
                override fun publish(id: Any, message: ExternalMessage): Ack {
                    entered.countDown()
                    release.await(TIMEOUT, SECONDS)
                    return publisher.publish(id, message)
                }
            }
        }
    }

    private companion object {

        const val CALENDAR = "ThirdPartyPublisherSpec.Calendar"

        /**
         * How long the latches wait, in seconds, so that a broken case fails instead of hanging.
         */
        const val TIMEOUT = 10L

        /**
         * How long closing is given to finish while an event is being published.
         */
        const val WAIT_MILLIS = 200L
    }
}
