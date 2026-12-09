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

import com.google.common.testing.NullPointerTester
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.spine.server.BoundedContextBuilder.Companion.assumingTests
import io.spine.server.bc.given.Given.CommandDispatchingRepository
import io.spine.server.bc.given.Given.NoOpCommandDispatcher
import io.spine.server.bc.given.Given.NoOpEventDispatcher
import io.spine.server.bc.given.ProjectAggregate
import io.spine.server.bc.given.ProjectProjection
import io.spine.server.bus.BusFilter
import io.spine.server.bus.Listener
import io.spine.server.commandbus.CommandDispatcher
import io.spine.server.entity.Repository
import io.spine.server.event.EventDispatcher
import io.spine.server.projection.ProjectionRepository
import io.spine.server.type.CommandEnvelope
import io.spine.server.type.EventEnvelope
import io.spine.test.bc.ProjectId
import io.spine.test.bc.command.BcCreateProject
import io.spine.testdata.Sample
import io.spine.testing.client.TestActorRequestFactory
import java.util.Optional
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Checks adding and removing the repositories and the dispatchers of the context with
 * [BoundedContextBuilder], and the properties of the builder that
 * [BoundedContextBuilderSpec] does not check.
 */
@DisplayName("`BoundedContextBuilder` should")
internal class BoundedContextBuilderRegistrationSpec {

    private lateinit var builder: BoundedContextBuilder

    @BeforeEach
    fun createBuilder() {
        builder = assumingTests(multiTenant = true)
    }

    @Test
    fun `not allow nulls`() {
        NullPointerTester()
            .testAllPublicInstanceMethods(builder)
    }

    @Nested inner class
    `return` {

        @Test
        fun `name if it was set`() {
            val name = javaClass.name
            BoundedContext.singleTenant(name).name().value shouldBe name
        }
    }

    @Nested inner class
    `if not given custom, create default` {

        @Test
        fun `'CommandBus' and 'EventBus' simultaneously`() {
            builder.build().use { context ->
                context.commandBus().shouldNotBeNull()
                context.eventBus().shouldNotBeNull()
            }
        }
    }

    @Test
    fun `support multi-tenancy`() {
        val multiTenant = assumingTests(multiTenant = true)
        multiTenant.isMultiTenant.shouldBeTrue()
    }

    @Nested inner class
    `manage repositories` {

        private val builder = assumingTests()
        private val repository: Repository<ProjectId, ProjectAggregate> =
            DefaultRepository.of(ProjectAggregate::class.java)

        @Test
        fun `add repository`() {
            builder.hasRepository(repository).shouldBeFalse()

            builder.add(repository)

            builder.hasRepository(repository).shouldBeTrue()
        }

        @Test
        fun `remove repository`() {
            builder.add(repository)
            builder.hasRepository(repository).shouldBeTrue()

            builder.remove(repository)
            builder.hasRepository(repository).shouldBeFalse()
        }

        @Test
        fun `add default repository for entity class`() {
            builder.hasRepository(repository).shouldBeFalse()

            builder.add(repository.entityClass())

            builder.hasRepository(repository.entityClass()).shouldBeTrue()
        }

        @Test
        fun `add default repository for entity class given as 'KClass'`() {
            builder.hasRepository(ProjectAggregate::class.java).shouldBeFalse()

            builder.add(ProjectAggregate::class)

            builder.hasRepository(ProjectAggregate::class.java).shouldBeTrue()
        }

        @Test
        fun `add default repository for entity class given as a type argument`() {
            builder.hasRepository(ProjectAggregate::class.java).shouldBeFalse()

            builder.add<ProjectAggregate>()

            builder.hasRepository(ProjectAggregate::class.java).shouldBeTrue()
        }

        @Test
        fun `remove repository by entity class`() {
            builder.add(repository)
            builder.hasRepository(repository).shouldBeTrue()

            builder.remove(repository.entityClass())
            builder.hasRepository(repository).shouldBeFalse()
        }
    }

    @Nested inner class
    `manage command dispatchers` {

        private val builder = assumingTests()
        private val dispatcher: CommandDispatcher = NoOpCommandDispatcher()
        private val repository = CommandDispatchingRepository()

        @Test
        fun `add command dispatcher`() {
            builder.hasCommandDispatcher(dispatcher).shouldBeFalse()

            builder.addCommandDispatcher(dispatcher)

            builder.hasCommandDispatcher(dispatcher).shouldBeTrue()
        }

        @Test
        fun `remove command dispatcher`() {
            builder.addCommandDispatcher(dispatcher)
            builder.hasCommandDispatcher(dispatcher).shouldBeTrue()

            builder.removeCommandDispatcher(dispatcher)
            builder.hasCommandDispatcher(dispatcher).shouldBeFalse()
        }

        @Test
        fun `register repository if it's passed as a command dispatcher`() {
            builder.hasRepository(repository).shouldBeFalse()
            builder.addCommandDispatcher(repository)
            builder.hasRepository(repository).shouldBeTrue()
        }

        @Test
        fun `remove registered repository if it's passed as a command dispatcher`() {
            builder.add(repository)
            builder.hasRepository(repository).shouldBeTrue()

            builder.removeCommandDispatcher(repository)
            builder.hasRepository(repository).shouldBeFalse()
        }

        @Test
        fun `check repository presence if it's queried as a command dispatcher`() {
            builder.add(repository)
            builder.hasCommandDispatcher(repository).shouldBeTrue()
        }

        @Test
        fun `accept a repository dispatching commands on its own`() {
            repository.messageClasses().shouldNotBeEmpty()

            val requestFactory =
                TestActorRequestFactory(BoundedContextBuilderRegistrationSpec::class.java)
            val command = requestFactory.command()
                .create(Sample.messageOfType(BcCreateProject::class.java))
            val outcome = repository.dispatch(CommandEnvelope.of(command))
            outcome.hasSuccess().shouldBeTrue()

            repository.create(Sample.messageOfType(ProjectId::class.java)).shouldNotBeNull()
        }
    }

    @Nested inner class
    `manage event dispatchers` {

        private val builder = assumingTests()
        private val dispatcher: EventDispatcher = NoOpEventDispatcher()
        private val repository =
            DefaultRepository.of(ProjectProjection::class.java) as ProjectionRepository<*, *, *>

        @Test
        fun `add event dispatcher`() {
            builder.hasEventDispatcher(dispatcher).shouldBeFalse()

            builder.addEventDispatcher(dispatcher)

            builder.hasEventDispatcher(dispatcher).shouldBeTrue()
        }

        @Test
        fun `remove event dispatcher`() {
            builder.addEventDispatcher(dispatcher)
            builder.hasEventDispatcher(dispatcher).shouldBeTrue()

            builder.removeEventDispatcher(dispatcher)
            builder.hasEventDispatcher(dispatcher).shouldBeFalse()
        }

        @Test
        fun `register repository if it's passed as event dispatcher`() {
            builder.hasRepository(repository).shouldBeFalse()
            builder.addEventDispatcher(repository)
            builder.hasRepository(repository).shouldBeTrue()
        }

        @Test
        fun `remove registered repository if it's passed as event dispatcher`() {
            builder.add(repository)
            builder.hasRepository(repository).shouldBeTrue()

            builder.removeEventDispatcher(repository)
            builder.hasRepository(repository).shouldBeFalse()
        }

        @Test
        fun `check repository presence if it's queried as an event dispatcher`() {
            builder.add(repository)
            builder.hasEventDispatcher(repository).shouldBeTrue()
        }
    }

    @Nested inner class
    `allow adding filters for` {

        @Test
        fun commands() {
            val filter = BusFilter<CommandEnvelope> { Optional.empty() }

            builder.addCommandFilter(filter)

            builder.build().use { context ->
                context.commandBus().hasFilter(filter).shouldBeTrue()
            }
        }

        @Test
        fun events() {
            val filter = BusFilter<EventEnvelope> { Optional.empty() }

            builder.addEventFilter(filter)

            builder.build().use { context ->
                context.eventBus().hasFilter(filter).shouldBeTrue()
            }
        }
    }

    @Nested inner class
    `allow adding listeners for` {

        @Test
        fun commands() {
            val listener = Listener<CommandEnvelope> { }

            builder.addCommandListener(listener)

            builder.build().use { context ->
                context.commandBus().hasListener(listener).shouldBeTrue()
            }
        }

        @Test
        fun events() {
            val listener = Listener<EventEnvelope> { }

            builder.addEventListener(listener)

            builder.build().use { context ->
                context.eventBus().hasListener(listener).shouldBeTrue()
            }
        }
    }
}
