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

package io.spine.server

import com.google.protobuf.Message
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeInstanceOf
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.spine.base.Identifier.newUuid
import io.spine.environment.DefaultMode
import io.spine.environment.Environment
import io.spine.environment.Tests
import io.spine.server.delivery.Delivery
import io.spine.server.given.LogRecorder
import io.spine.server.given.RecordingStorageFactory
import io.spine.server.storage.RecordSpec
import io.spine.server.storage.RecordStorage
import io.spine.server.storage.StorageFactory
import io.spine.server.storage.StorageGroup
import io.spine.server.storage.memory.InMemoryStorageFactory
import io.spine.server.storage.system.SystemAwareStorageFactory
import io.spine.server.transport.memory.InMemoryTransportFactory
import java.util.logging.Level
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("`ServerEnvironment` should")
internal class ServerEnvironmentSpec {

    @Test
    fun `be built with the Kotlin DSL, with the technologies for a type of environment`() {
        val storage = InMemoryStorageFactory.newInstance()
        val transport = InMemoryTransportFactory.newInstance()

        val environment = serverEnvironment {
            under<Tests> {
                type shouldBe Tests::class.java
                use(storage)
                use(transport)
            }
        }

        val storageFactory = environment.storageFactory()
        storageFactory.shouldBeInstanceOf<SystemAwareStorageFactory>()
        storageFactory.delegate() shouldBeSameInstanceAs storage
        environment.transportFactory() shouldBeSameInstanceAs transport
    }

    @Test
    fun `use in-memory storage and transport, and a local delivery, in tests by default`() {
        val environment = serverEnvironment {}

        val storageFactory = environment.storageFactory()
        storageFactory.shouldBeInstanceOf<SystemAwareStorageFactory>()
        storageFactory.delegate().shouldBeInstanceOf<InMemoryStorageFactory>()
        environment.transportFactory().shouldBeInstanceOf<InMemoryTransportFactory>()
        environment.delivery() shouldBeSameInstanceAs environment.delivery()
        environment.tracing().isPresent.shouldBeFalse()
    }

    @Test
    fun `create the storages of the default delivery with its storage factory`() {
        val factory = RecordingStorageFactory()
        val environment = serverEnvironment {
            under<Tests> { use(factory) }
        }

        environment.delivery()

        factory.contexts shouldContain Delivery.contextSpec(/* multiTenant = */ false).name()
    }

    @Test
    fun `not warn about the default delivery in tests`() {
        val environment = serverEnvironment {}

        warningsDuring { environment.delivery() }.shouldBeEmpty()
    }

    @Nested inner class
    `in the default mode` {

        private val mode = Environment.instance()

        @BeforeEach
        fun setDefaultMode() {
            mode.setTo(DefaultMode::class.java)
        }

        @AfterEach
        fun resetMode() {
            mode.reset()
        }

        @Test
        fun `not create a delivery without a storage factory`() {
            val environment = serverEnvironment {}

            val error = shouldThrow<IllegalStateException> {
                environment.delivery()
            }

            error.message shouldContain "storage factory"
        }

        @Test
        fun `warn once that the default delivery suits only a single node`() {
            val environment = serverEnvironment {
                under<DefaultMode> { use(InMemoryStorageFactory.newInstance()) }
            }

            val warnings = warningsDuring {
                environment.delivery()
                environment.delivery()
            }

            warnings shouldHaveSize 1
            val warning = warnings.first()
            warning shouldContain "`DefaultMode`"
            warning shouldContain "single node"
            warning shouldContain "`ShardedWorkRegistry`"
            warning shouldContain ".under(DefaultMode.class, env -> env.use(delivery))"
        }

        @Test
        fun `not warn if a delivery is configured`() {
            val storageFactory = InMemoryStorageFactory.newInstance()
            val delivery = Delivery.local(nodeId { value = newUuid() }, storageFactory)
            val environment = serverEnvironment {
                under<DefaultMode> {
                    use(storageFactory)
                    use(delivery)
                }
            }

            warningsDuring { environment.delivery() }.shouldBeEmpty()
        }
    }

    @Test
    fun `have a node of its own`() {
        val first = serverEnvironment {}
        val second = serverEnvironment {}

        first.nodeId shouldNotBe second.nodeId
    }

    @Test
    fun `not be built twice by one builder`() {
        val builder = ServerEnvironment.newBuilder()
        builder.build()

        shouldThrow<IllegalStateException> {
            builder.build()
        }
    }

    @Test
    fun `not be configured after it is built`() {
        lateinit var configurator: ServerEnvironment.TypeConfigurator
        val builder = ServerEnvironment.newBuilder()
            .under<Tests> { configurator = this }
        builder.build()

        shouldThrow<IllegalStateException> {
            configurator.use(InMemoryTransportFactory.newInstance())
        }
    }

    @Test
    fun `close the factories of its technologies`() {
        val storage = InMemoryStorageFactory.newInstance()
        val transport = InMemoryTransportFactory.newInstance()
        val environment = serverEnvironment {
            under<Tests> {
                use(storage)
                use(transport)
            }
        }
        environment.storageFactory()
        environment.transportFactory()

        environment.close()

        environment.isOpen.shouldBeFalse()
        storage.isOpen.shouldBeFalse()
        transport.isOpen.shouldBeFalse()
    }

    @Test
    fun `close the factories of its technologies once`() {
        val storage = StorageFactoryCountingClosings()
        val environment = serverEnvironment {
            under<Tests> { use(storage) }
        }

        environment.close()
        environment.close()

        storage.closings shouldBe 1
    }

    @Test
    fun `name the factory that failed to close`() {
        val storage = StorageFactoryCountingClosings(failure = "The factory failed to close.")
        val environment = serverEnvironment {
            under<Tests> { use(storage) }
        }

        val error = shouldThrow<IllegalStateException> {
            environment.close()
        }

        error.message shouldContain "StorageFactory"
        error.cause?.message shouldContain "The factory failed to close."
    }

    /**
     * Obtains the warnings that `ServerEnvironment` logs while the given block runs.
     */
    private fun warningsDuring(block: () -> Unit): List<String> =
        LogRecorder(ServerEnvironment::class.java, Level.WARNING).use {
            block()
            it.messages
        }
}

/**
 * An in-memory storage factory that counts the calls to [close].
 *
 * @param failure The message of the error that each call to [close] throws, if any.
 */
private class StorageFactoryCountingClosings(
    private val failure: String? = null
) : StorageFactory {

    private val delegate = InMemoryStorageFactory.newInstance()

    var closings = 0
        private set

    override fun <I : Any, R : Message> createRecordStorage(
        context: ContextSpec,
        recordSpec: RecordSpec<I, R>,
        group: StorageGroup?
    ): RecordStorage<I, R> = delegate.createRecordStorage(context, recordSpec, group)

    override fun isOpen(): Boolean = delegate.isOpen

    override fun close() {
        closings++
        failure?.let { error(it) }
        delegate.close()
    }
}
