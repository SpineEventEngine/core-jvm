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

package io.spine.client

import com.google.protobuf.Timestamp
import com.google.protobuf.timestamp
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.spine.testing.logging.LoggingTest
import io.spine.testing.logging.mute.MuteLogging
import java.util.function.Consumer
import java.util.logging.Level
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@MuteLogging
@DisplayName("`Consumers` should")
internal class ConsumersSpec : LoggingTest(Consumers::class.java, Level.ALL) {

    private val message = timestamp { seconds = 100 }
    private val received = mutableListOf<Timestamp>()
    private val recording = Consumer<Timestamp> { received += it }
    private val failure = IllegalStateException("The consumer fails on purpose.")

    @BeforeEach
    fun startIntercepting() = interceptLogging()

    @AfterEach
    fun stopIntercepting() = restoreLogging()

    @Test
    fun `pass a message once to a consumer added twice`() {
        val consumers = newBuilder()
            .add(recording)
            .add(recording)
            .build()

        consumers.toObserver().onNext(message)

        received shouldContainExactly listOf(message)
    }

    @Test
    fun `pass a failed consumer to the error handler, and the message to the next consumer`() {
        val failing = Consumer<Timestamp> { throw failure }
        val errors = mutableListOf<Pair<Consumer<Timestamp>, Throwable>>()
        val consumers = newBuilder()
            .add(failing)
            .add(recording)
            .onConsumingError { consumer, error -> errors += consumer to error }
            .build()

        consumers.toObserver().onNext(message)

        errors shouldContainExactly listOf(failing to failure)
        received shouldContainExactly listOf(message)
    }

    @Test
    fun `log the failure of a consumer, naming the consumer and the type of the message`() {
        val consumers = newBuilder()
            .add(FailingConsumer(failure))
            .build()

        consumers.toObserver().onNext(message)

        val record = assertLog().record()
        record.isError()
        record.hasMessageThat().contains("`$FAILING_CONSUMER`")
        record.hasMessageThat().contains("`com.google.protobuf.Timestamp`")
    }

    @Test
    fun `refuse to be built with no consumers`() {
        val error = shouldThrow<IllegalStateException> { newBuilder().build() }

        error.message shouldBe "At least one message consumer must be supplied."
    }

    private fun newBuilder() = Consumers.newBuilder(Timestamp::class.java)
}

private const val FAILING_CONSUMER = "a failing consumer"

/**
 * A consumer that always throws the given exception.
 */
private class FailingConsumer(private val failure: Exception) : Consumer<Timestamp> {

    override fun accept(message: Timestamp) = throw failure

    override fun toString(): String = FAILING_CONSUMER
}
