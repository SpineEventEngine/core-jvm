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

import com.example.ForeignClass
import com.google.common.collect.ImmutableSet
import com.google.common.testing.EqualsTester
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.comparables.shouldBeGreaterThan
import io.kotest.matchers.comparables.shouldBeLessThan
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.optional.shouldBeEmpty
import io.kotest.matchers.optional.shouldBePresent
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.types.shouldBeSameInstanceAs
import io.spine.annotation.Internal
import io.spine.base.EventMessage
import io.spine.core.BoundedContextName
import io.spine.core.BoundedContextNames
import io.spine.logging.Level.Companion.DEBUG
import io.spine.logging.toJavaLogging
import io.spine.server.BoundedContextBuilder.Companion.assumingTests
import io.spine.server.bc.given.FinishedProjectProjection
import io.spine.server.bc.given.ProjectAggregate
import io.spine.server.bc.given.ProjectAggregateRepository
import io.spine.server.bc.given.ProjectProcessManager
import io.spine.server.bc.given.ProjectProjection
import io.spine.server.bc.given.ProjectReport
import io.spine.server.bc.given.SecretProjectRepository
import io.spine.server.bc.given.TestEventSubscriber
import io.spine.server.bus.Listener
import io.spine.server.commandbus.CommandDispatcherDelegate
import io.spine.server.dispatch.DispatchOutcome
import io.spine.server.dispatch.DispatchOutcomes.successfulOutcome
import io.spine.server.entity.Entity
import io.spine.server.entity.Repository
import io.spine.server.event.EventDispatcher
import io.spine.server.event.Reaction
import io.spine.server.event.React
import io.spine.server.type.CommandClass
import io.spine.server.type.CommandEnvelope
import io.spine.server.type.EventClass
import io.spine.server.type.EventEnvelope
import io.spine.system.server.ConstraintViolated
import io.spine.system.server.NoOpSystemClient
import io.spine.system.server.SystemClient
import io.spine.system.server.SystemBoundedContexts.systemOf
import io.spine.system.server.SystemContext
import io.spine.test.bc.Project
import io.spine.test.bc.SecretProject
import io.spine.test.commandbus.command.CmdBusCreateProject
import io.spine.test.shared.event.SomethingElseHappened
import io.spine.test.shared.event.SomethingHappened
import io.spine.testing.TestValues
import io.spine.testing.logging.Interceptor
import io.spine.type.TypeName
import java.util.function.BooleanSupplier
import java.util.logging.Level
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows

/**
 * Tests of [BoundedContext].
 *
 * Messages used in this test suite are defined in:
 *
 *  * `spine/test/bc/project.proto` — data types
 *  * `spine/test/bc/commands.proto` — commands
 *  * `spine/test/bc/events.proto` — events.
 */
@DisplayName("`BoundedContext` should")
@Suppress("TestFunctionName") // For readability of methods named after class names.
internal class BoundedContextSpec {

    private lateinit var context: BoundedContext

    private val subscriber = TestEventSubscriber()

    private var handlersRegistered = false

    @BeforeEach
    fun setUp() {
        context = assumingTests(/* multiTenant = */ true)
            .build()
    }

    @AfterEach
    fun tearDown() {
        if (handlersRegistered) {
            context.eventBus().unregister(subscriber)
        }
        if (context.isOpen) {
            context.close()
        }
    }

    /** Registers all test repositories, handlers, etc. */
    private fun registerAll() {
        context.register(DefaultRepository.of(ProjectAggregate::class.java))
        context.eventBus().register(subscriber)
        handlersRegistered = true
    }

    @Nested
    @DisplayName("provide access to")
    internal inner class Return {

        @Test
        fun CommandBus() {
            context.commandBus() shouldNotBe null
        }

        @Test
        fun EventBus() {
            context.eventBus() shouldNotBe null
        }

        @Test
        fun Stand() {
            context.stand() shouldNotBe null
        }

        @Test
        fun `multi-tenancy state`() {
            assumingTests(/* multiTenant = */ true)
                .build().use {
                    it.isMultiTenant shouldBe true
                }
        }

        @Test
        fun SystemClient() {
            context.systemClient() shouldNotBe null
        }
    }

    @Nested
    @DisplayName("provide guarded internal access to")
    inner class InternalAccess {

        private lateinit var access: BoundedContext.InternalAccess

        @BeforeEach
        fun getAccess() {
            access = context.internalAccess()
        }

        @Test
        fun IntegrationBroker() {
            access.broker() shouldNotBe null
        }

        @Test
        fun `prohibiting access from outside of the 'server' package`() {
            assertThrows<SecurityException> {
                ForeignClass.callInternalOf(context)
            }
        }

        @Test
        fun `prohibiting creation from outside of the 'server' package`() {
            assertThrows<SecurityException> {
                ForeignClass.createInternalAccessOf(context)
            }
        }
    }

    @Nested
    @DisplayName("register")
    internal inner class Register {

        @Test
        fun AggregateRepository() =
            registerAndAssertRepository(DefaultRepository.of(ProjectAggregate::class.java))

        @Test
        fun ProcessManagerRepository() =
            registerAndAssertRepository(DefaultRepository.of(ProjectProcessManager::class.java))

        @Test
        fun ProjectionRepository() =
            registerAndAssertRepository(DefaultRepository.of(ProjectReport::class.java))

        /**
         * Registers the given repository and asserts that the context has entities of
         * the type that the repository manages.
         */
        private inline fun <I : Any, reified E : Entity<I, *>> registerAndAssertRepository(
            repository: Repository<I, E>
        ) {
            context.register(repository)
            context.hasEntitiesOfType<E>() shouldBe true
        }

        @Test
        fun `a 'DefaultRepository' via passed entity class`() {
            context.register(ProjectAggregate::class.java)
            context.hasEntitiesOfType<ProjectAggregate>() shouldBe true
        }
    }

    @Nested
    @DisplayName("test presence of entities by")
    internal inner class EntityTypePresence {

        @Nested
        @DisplayName("entity state class for")
        internal inner class ByEntityStateClass {

            @Test
            fun `visible entities`() {
                context.register(ProjectAggregate::class.java)
                context.hasEntitiesWithState<Project>() shouldBe true
            }

            @Test
            @DisplayName("invisible entities")
            fun invisible() {
                context.register(SecretProjectRepository())
                context.hasEntitiesWithState<SecretProject>() shouldBe true
            }
        }

        @Nested
        @DisplayName("entity class for")
        internal inner class ByEntityClass {

            @Test
            fun `visible entities`() {
                context.register(ProjectAggregate::class.java)
                context.hasEntitiesOfType<ProjectAggregate>() shouldBe true
            }

            @Test
            fun `invisible entities`() {
                // Process Managers are invisible by default.
                context.register(ProjectProcessManager::class.java)

                context.hasEntitiesOfType<ProjectProcessManager>() shouldBe true
            }
        }
    }

    @Test
    fun `propagate registered repositories to 'Stand'`() {
        assumingTests().build().use { context ->
            val stand = context.stand()

            val repo = DefaultRepository.of(ProjectAggregate::class.java)
            val stateType = TypeName.of(Project::class.java)

            // No type until registration at the context.
            stand.exposedTypes() shouldNotContain stateType

            context.register(repo)

            // After registration, the type is exposed.
            stand.exposedTypes() shouldContain stateType
        }
    }

    @Test
    fun `not allow two entity repositories with entities of same state`() {
        val firstRepo = DefaultRepository.of(FinishedProjectProjection::class.java)
        val secondRepo = DefaultRepository.of(ProjectProjection::class.java)

        context.register(firstRepo)
        assertThrows<IllegalStateException> {
            context.register(secondRepo)
        }
    }

    @Test
    fun `assign storage during registration if repository does not have one`() {
        val repository = DefaultRepository.of(ProjectAggregate::class.java)
        context.register(repository)
        repository.storageAssigned() shouldBe true
    }

    @Nested
    @DisplayName("assign own multi-tenancy state to")
    internal inner class AssignMultiTenancyState {

        private lateinit var context: BoundedContext

        @Test
        fun CommandBus() {
            context = multiTenant()
            assertMultiTenancyEqual(
                { context.isMultiTenant },
                { context.commandBus().isMultiTenant }
            )

            context = singleTenant()
            assertMultiTenancyEqual(
                { context.isMultiTenant },
                { context.commandBus().isMultiTenant }
            )
        }

        @Test
        fun Stand() {
            context = multiTenant()

            assertMultiTenancyEqual(
                { context.isMultiTenant },
                { context.stand().isMultiTenant }
            )

            context = singleTenant()

            assertMultiTenancyEqual(
                { context.isMultiTenant },
                { context.stand().isMultiTenant }
            )
        }

        private fun assertMultiTenancyEqual(s1: BooleanSupplier, s2: BooleanSupplier) {
            s1.asBoolean shouldBe s2.asBoolean
        }

        private fun multiTenant(): BoundedContext =
            assumingTests(/* multiTenant = */ true)
                .build()

        private fun singleTenant(): BoundedContext =
            assumingTests(/* multiTenant = */ false)
                .build()
    }

    /**
     * Simply checks that the result isn't empty to cover the integration with
     * [VisibilityGuard].
     *
     * The result includes internal state types too. See [VisibilityGuardTest] for how
     * the guard hides their repositories.
     */
    @Test
    fun `obtain entity types`() {
        context.stateTypes().shouldBeEmpty()
        registerAll()
        context.stateTypes().shouldNotBeEmpty()
    }

    @Test
    fun `throw 'ISE' when obtaining a repository for non-registered entity state class`() {
        // Attempt to get a repository without registering.
        assertThrows<IllegalStateException> {
            context.internalAccess().findRepository(Project::class.java)
        }
    }

    @Test
    fun `not expose internal aggregates`() {
        context.register(SecretProjectRepository())
        context.internalAccess().findRepository(SecretProject::class.java).shouldBeEmpty()
    }

    @Test
    @DisplayName("prohibit 3rd-party descendants")
    fun `prohibit 3rd-party descendants`() {
        assertThrows<IllegalStateException> {
            object : BoundedContext(assumingTests()) {
                @Internal
                override fun systemClient(): SystemClient = TestValues.nullRef()

                @Internal
                override fun domainContext(): BoundedContext = TestValues.nullRef()
            }
        }
    }

    @Nested inner class
    `know its domain context` {

        @Test
        fun `being the domain context itself`() {
            context.internalAccess().domainContext() shouldBeSameInstanceAs context
        }

        @Test
        fun `through its System context`() {
            systemOf(context).internalAccess().domainContext() shouldBeSameInstanceAs context
        }

        @Test
        fun `refusing a second domain context for a System context`() {
            assumingTests().build().use { another ->
                val system = systemOf(context)
                val error = assertThrows<IllegalStateException> {
                    system.attachDomain(another)
                }
                error.message shouldContain "`$system`"
                error.message shouldContain "`$context`"
                error.message shouldContain "`$another`"
            }
        }
    }

    @Nested
    @DisplayName("when closing")
    internal inner class ClosingContext {
        private val contextName: BoundedContextName = BoundedContextNames.newName("TestDomain")
        private val systemContextName: BoundedContextName = contextName.toSystem()
        private val debugLevel: Level = DEBUG.toJavaLogging()

        private lateinit var domainInterceptor: Interceptor
        private lateinit var systemInterceptor: Interceptor

        @BeforeEach
        fun closeContext() {
            val context = assumingTests(contextName.value).build()
            domainInterceptor = Interceptor(DomainContext::class.java, debugLevel)
            domainInterceptor.intercept()
            systemInterceptor = Interceptor(SystemContext::class.java, debugLevel)
            systemInterceptor.intercept()

            context.close()
        }

        @AfterEach
        fun releaseInterceptors() {
            domainInterceptor.release()
            systemInterceptor.release()
        }

        @Test
        fun `log its closing`() {
            domainInterceptor.assertLog().record().run {
                hasLevelThat().isEqualTo(debugLevel)
                hasMessageThat().contains(contextName.value)
            }
        }

        @Test
        fun `close its System context`() {
            systemInterceptor.assertLog().record().run {
                hasLevelThat().isEqualTo(debugLevel)
                hasMessageThat().contains(systemContextName.value)
            }
        }
    }

    @Test
    fun `return its name in 'toString()'`() {
        val name = TestValues.randomString()
        assumingTests(name).build().use {
            it.toString() shouldBe name
        }
    }

    @Nested internal inner class
    `refuse a repository as an event dispatcher` {

        @Test
        fun `registered directly`() {
            assertThrows<IllegalArgumentException> {
                context.registerEventDispatcher(SecretProjectRepository())
            }
        }

        @Test
        fun `exposed by a probe, leaving the probe not installed`() {
            val probe = RepositoryExposingProbe()
            assertThrows<IllegalArgumentException> {
                context.install(probe)
            }
            context.hasProbe() shouldBe false
            probe.isRegistered() shouldBe false
            context.commandBus().hasListener(probe.commandListener()) shouldBe false
            context.eventBus().hasListener(probe.eventListener()) shouldBe false
        }
    }

    @Test
    fun `be equal to another context by its name`() {
        val c1 = closedAfterBuild(assumingTests("One"))
        val c2 = closedAfterBuild(assumingTests("Two"))
        val c1m = closedAfterBuild(assumingTests("One", /* multiTenant = */ true))
        val c2m = closedAfterBuild(assumingTests("Two", /* multiTenant = */ true))
        EqualsTester()
            .addEqualityGroup(c1, c1m)
            .addEqualityGroup(c2, c2m)
            .testEquals()
    }

    @Test
    fun `be comparable by its name`() {
        val c1 = closedAfterBuild(assumingTests("1"))
        val c2 = closedAfterBuild(assumingTests("2"))
        c1 shouldBeLessThan c2
        c2 shouldBeGreaterThan c1
        c1 shouldBe closedAfterBuild(assumingTests("1", /* multiTenant = */ true))
    }

    /**
     * Builds a context and closes it at once.
     *
     * Two open contexts cannot have one name, but a closed context no longer holds its name.
     * So the closed contexts compared here can have equal names.
     */
    private fun closedAfterBuild(builder: BoundedContextBuilder): BoundedContext =
        builder.build().also { it.close() }

    @Nested
    @DisplayName("support diagnostics via `Probe`")
    inner class SupportBlackboxProbe {

        private val probe: BoundedContext.Probe = EmptyProbe()

        @BeforeEach
        fun installProbe() {
            context.install(probe)
        }

        @AfterEach
        fun removeProbe() {
            if (context.hasProbe()) {
                context.removeProbe()
            }
        }

        @Test
        fun installation() {
            context.hasProbe() shouldBe true
            context.probe().shouldBePresent {
                it shouldBe probe
            }
        }

        @Test
        fun removal() {
            context.hasProbe() shouldBe true
            context.removeProbe()
            context.hasProbe() shouldBe false
        }

        @Test
        fun `allowing passing the same probe`() {
            assertDoesNotThrow {
                context.install(probe)
            }
        }

        @Test
        fun `prohibiting setting another probe`() {
            assertThrows<IllegalStateException> {
                context.install(EmptyProbe())
            }
        }

        @Test
        fun `removal when the context closes`() {
            context.close()
            context.hasProbe() shouldBe false
        }

        @Test
        fun `prohibiting removal when no probe is installed`() {
            context.removeProbe()

            assertThrows<IllegalStateException> {
                context.removeProbe()
            }
        }

        @Test
        fun `registering a dispatcher of commands with the 'CommandBus' until removal`() {
            val createProject = CommandClass.from(CmdBusCreateProject::class.java)
            context.removeProbe()

            context.install(CommandDispatchingProbe())
            context.commandBus().registeredCommandClasses() shouldContain createProject

            context.removeProbe()
            context.commandBus().registeredCommandClasses() shouldNotContain createProject
        }
    }

    @Nested
    @DisplayName("refuse to create a context whose builder has no")
    inner class RefuseIncompleteBuilder {

        private val builder = assumingTests()

        @Test
        fun `storage factory`() {
            failToCreate() shouldContain "storage factory"
        }

        @Test
        fun delivery() {
            builder.setStorageFactory(access().storageFactory())

            failToCreate() shouldContain "delivery"
        }

        @Test
        fun `transport factory`() {
            builder.setStorageFactory(access().storageFactory())
                .setDelivery(access().delivery())

            failToCreate() shouldContain "transport factory"
        }

        @Test
        fun `'Stand'`() {
            builder.setStorageFactory(access().storageFactory())
                .setDelivery(access().delivery())
                .setTransportFactory(access().transportFactory())

            failToCreate() shouldContain "`Stand`"
        }

        /**
         * Obtains the internal access to the context of the spec, whose technologies
         * the cases lend to the builder.
         */
        private fun access(): BoundedContext.InternalAccess = context.internalAccess()

        /**
         * Creates a context with the builder, expecting it to fail.
         *
         * @return The message of the failure.
         */
        private fun failToCreate(): String {
            val error = assertThrows<IllegalStateException> {
                DomainContext.newInstance(builder, NoOpSystemClient.INSTANCE)
            }
            return error.message.shouldNotBeNull()
        }
    }

    @Nested
    @DisplayName("throw the first failure of closing, with the later one suppressed, if")
    inner class KeepFirstCloseFailure {

        private val repositoryFailure = IllegalStateException("The repository failed to close.")

        @Test
        fun `the 'onBeforeClose' action fails, and then a repository fails to close`() {
            val actionFailure = IllegalStateException("The action failed.")
            val context = assumingTests()
                .setOnBeforeClose { throw actionFailure }
                .add(RepositoryFailingToClose(repositoryFailure))
                .build()

            val error = assertThrows<IllegalStateException> {
                context.close()
            }

            error shouldBeSameInstanceAs actionFailure
            error.suppressed.toList() shouldBe listOf(repositoryFailure)
        }

        @Test
        fun `a repository fails to close, and then the probe fails to unregister`() {
            val probeFailure = IllegalStateException("The probe failed to unregister.")
            val context = assumingTests()
                .add(RepositoryFailingToClose(repositoryFailure))
                .build()
            context.install(ProbeFailingToUnregister(probeFailure))

            val error = assertThrows<IllegalStateException> {
                context.close()
            }

            error shouldBeSameInstanceAs repositoryFailure
            error.suppressed.toList() shouldBe listOf(probeFailure)
        }
    }

    @Test
    fun `allow only one action to run after the context is closed`() {
        val domain = context as DomainContext

        // The context built for tests already closes its application after it is closed.
        assertThrows<IllegalStateException> {
            domain.runAfterClose { }
        }
    }

    @Test
    fun `call 'onBeforeClose' when configured`() {
        var called = false
        val context = assumingTests()
            .setOnBeforeClose { called = true }
            .build()
        context.use {
            it.close()
        }
        called shouldBe true
    }
}

private class EmptyProbe : BoundedContext.Probe {
    private lateinit var context: BoundedContext
    override fun registerWith(context: BoundedContext) {
        this.context = context
    }
    override fun isRegistered(): Boolean = this::context.isInitialized
    override fun commandListener(): Listener<CommandEnvelope> = Listener { _ -> }
    override fun eventListener(): Listener<EventEnvelope> = Listener { _ -> }
    override fun eventDispatchers(): Set<EventDispatcher> = mutableSetOf(
            StubReaction1(), StubReaction2(), StubReaction3()
        )
}

/**
 * A probe that exposes a repository as its event dispatcher.
 *
 * Its listeners stay the same instances, so a test can look for them on the buses.
 */
private class RepositoryExposingProbe : BoundedContext.Probe {
    private var context: BoundedContext? = null
    private val commands = Listener<CommandEnvelope> { _ -> }
    private val events = Listener<EventEnvelope> { _ -> }
    override fun registerWith(context: BoundedContext) {
        this.context = context
    }
    override fun isRegistered(): Boolean = context != null
    override fun unregister() {
        super.unregister()
        context = null
    }
    override fun commandListener(): Listener<CommandEnvelope> = commands
    override fun eventListener(): Listener<EventEnvelope> = events
    override fun eventDispatchers(): Set<EventDispatcher> = setOf(SecretProjectRepository())
}

/**
 * A repository of the projects that fails to close with the given exception.
 */
private class RepositoryFailingToClose(
    private val failure: RuntimeException
) : ProjectAggregateRepository() {

    override fun close() {
        super.close()
        throw failure
    }
}

/**
 * A probe that fails to unregister with the given exception.
 */
private class ProbeFailingToUnregister(
    private val failure: RuntimeException
) : BoundedContext.Probe {

    private var context: BoundedContext? = null
    override fun registerWith(context: BoundedContext) {
        this.context = context
    }
    override fun isRegistered(): Boolean = context != null
    override fun unregister() {
        super.unregister()
        context = null
        throw failure
    }
    override fun commandListener(): Listener<CommandEnvelope> = Listener { _ -> }
    override fun eventListener(): Listener<EventEnvelope> = Listener { _ -> }
    override fun eventDispatchers(): Set<EventDispatcher> = setOf()
}

/**
 * A probe whose only event dispatcher handles a command, and no events.
 */
private class CommandDispatchingProbe : BoundedContext.Probe {
    private var context: BoundedContext? = null
    private val dispatcher = CreateProjectDelegate()
    override fun registerWith(context: BoundedContext) {
        this.context = context
    }
    override fun isRegistered(): Boolean = context != null
    override fun unregister() {
        super.unregister()
        context = null
    }
    override fun commandListener(): Listener<CommandEnvelope> = Listener { _ -> }
    override fun eventListener(): Listener<EventEnvelope> = Listener { _ -> }
    override fun eventDispatchers(): Set<EventDispatcher> = setOf(dispatcher)
}

/**
 * An event dispatcher that handles the `CmdBusCreateProject` commands, and so is
 * registered with the `CommandBus` of its context.
 */
private class CreateProjectDelegate : EventDispatcher, CommandDispatcherDelegate {

    override fun messageClasses(): ImmutableSet<EventClass> = ImmutableSet.of()

    override fun dispatch(envelope: EventEnvelope): DispatchOutcome =
        successfulOutcome(envelope)

    override fun commandClasses(): ImmutableSet<CommandClass> =
        CommandClass.setOf(CmdBusCreateProject::class.java)

    override fun dispatchCommand(envelope: CommandEnvelope): DispatchOutcome =
        successfulOutcome(envelope)
}

private class StubReaction1: Reaction<SomethingHappened>() {
    @React
    override fun whenever(event: SomethingHappened): Iterable<EventMessage> = setOf()
}

private class StubReaction2: Reaction<SomethingElseHappened>() {
    @React
    override fun whenever(event: SomethingElseHappened): Iterable<EventMessage> = setOf()
}

/**
 * A policy that reacts to an event of the System context.
 */
private class StubReaction3: Reaction<ConstraintViolated>() {
    @React
    override fun whenever(event: ConstraintViolated): Iterable<EventMessage> = setOf()

}
