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

import com.google.protobuf.Timestamp
import com.google.protobuf.util.Timestamps
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.assertions.withClue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.collections.shouldNotContain
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.spine.base.CommandMessage
import io.spine.base.Time.currentTime
import io.spine.core.Event
import io.spine.core.TenantId
import io.spine.core.tenantId
import io.spine.environment.Tests
import io.spine.grpc.StreamObservers.noOpObserver
import io.spine.server.aggregate.given.history.HistoryReadingAggregate
import io.spine.server.aggregate.given.history.StateHistoryTestRepository
import io.spine.server.entity.Entity
import io.spine.server.entity.Repository
import io.spine.server.given.JournalTrackingFactory
import io.spine.server.given.RecordingStorageFactory
import io.spine.server.procman.given.journal.JournalTestPmRepo
import io.spine.server.procman.given.journal.JournalTestProcman
import io.spine.server.projection.StateHistoryProjectionRepository
import io.spine.server.projection.given.TestProjection
import io.spine.server.storage.StorageFactory
import io.spine.server.tenant.TenantAwareRunner
import io.spine.test.aggregate.ProjectId
import io.spine.test.aggregate.command.aggAddTask
import io.spine.test.aggregate.command.aggCreateProject
import io.spine.test.procman.command.pmCreateProject
import io.spine.test.procman.event.pmProjectCreated
import io.spine.testing.client.TestActorRequestFactory
import io.spine.testing.server.TestEventFactory
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import io.spine.test.procman.ProjectId as ProcessId
import io.spine.test.projection.ProjectId as ProjectionId

@DisplayName("`Application` should, for the histories of entities,")
internal class ApplicationHistoryTruncationSpec {

    private val project = ProjectId.generate()
    private val process = ProcessId.newBuilder().setId("process").build()

    private lateinit var application: Application

    @AfterEach
    fun closeApplication() {
        if (::application.isInitialized) {
            application.close()
        }
    }

    @Nested inner class
    `truncate the event histories of all entities` {

        @Test
        fun `including an aggregate added by its class`() {
            start(singleTenantContext("Projects") { add(HistoryReadingAggregate::class.java) })
            post(createProject())
            projectEvents() shouldHaveSize 1

            application.truncateEventHistory(now())

            projectEvents().shouldBeEmpty()
        }

        @Test
        fun `including a process manager that records its events`() {
            start(singleTenantContext("Processes") { add(JournalTestPmRepo()) })
            post(createProcess())
            processEvents() shouldHaveSize 1

            application.truncateEventHistory(now())

            processEvents().shouldBeEmpty()
        }

        @Test
        fun `in every context`() {
            start(
                singleTenantContext("Projects") { add(HistoryReadingAggregate::class.java) },
                singleTenantContext("Processes") { add(JournalTestPmRepo()) }
            )
            post(createProject())
            post(createProcess())

            application.truncateEventHistory(now())

            projectEvents().shouldBeEmpty()
            processEvents().shouldBeEmpty()
        }

        @Test
        fun `keeping the events created at the given time or later`() {
            start(singleTenantContext("Projects") { add(HistoryReadingAggregate::class.java) })
            post(createProject())
            post(addTask())
            post(addTask())
            val (third, second, first) = projectEvents()
            withClue("The second event must be created later than the first one.") {
                Timestamps.compare(second.timestamp(), first.timestamp()) shouldBe 1
            }

            application.truncateEventHistory(second.timestamp())

            projectEvents() shouldContainExactly listOf(third, second)
        }

        @Test
        fun `creating no journal for a repository that records no events`() {
            val storages = JournalTrackingFactory()
            start(
                singleTenantContext("Processes") { add(JournalTestPmRepo(journaling = false)) },
                storages = storages
            )
            post(createProcess())

            application.truncateEventHistory(now())

            storages.hasJournalOf(JournalTestProcman::class.java) shouldBe false
        }

        @Test
        fun `even if truncating some of them fails`() {
            start(
                singleTenantContext("Projects") { add(HistoryReadingAggregate::class.java) },
                singleTenantContext("Processes") { add(JournalTestPmRepo()) },
                storages = JournalTrackingFactory(HistoryReadingAggregate::class.java)
            )
            post(createProject())
            post(createProcess())

            val failure = shouldThrow<IllegalStateException> {
                application.truncateEventHistory(now())
            }

            failure.message shouldContain "Cannot delete"
            projectEvents() shouldHaveSize 1
            processEvents().shouldBeEmpty()
        }

        @Test
        fun `throwing the first failure with the later ones suppressed`() {
            start(
                singleTenantContext("Projects") { add(HistoryReadingAggregate::class.java) },
                singleTenantContext("Processes") { add(JournalTestPmRepo()) },
                storages = JournalTrackingFactory(
                    HistoryReadingAggregate::class.java,
                    JournalTestProcman::class.java
                )
            )

            val failure = shouldThrow<IllegalStateException> {
                application.truncateEventHistory(now())
            }

            failure.message shouldContain "AggProject"
            failure.suppressed shouldHaveSize 1
            failure.suppressed.first().message shouldContain "ElephantProcess"
        }
    }

    @Nested inner class
    `truncate the event history of one class` {

        @Test
        fun `keeping the histories of the other classes`() {
            start(singleTenantContext("Work") {
                add(HistoryReadingAggregate::class.java)
                add(JournalTestPmRepo())
            })
            post(createProject())
            post(createProcess())

            application.truncateEventHistory(HistoryReadingAggregate::class.java, now())

            projectEvents().shouldBeEmpty()
            processEvents() shouldHaveSize 1

            application.truncateEventHistory(JournalTestProcman::class.java, now())

            processEvents().shouldBeEmpty()
        }

        @Test
        fun `even if its repository does not record the events anymore`() {
            val repository = JournalTestPmRepo(journaling = false)
            start(singleTenantContext("Processes") { add(repository) })
            val journal = repository.journal()
            journal.write(earlierEvent())
            journal.historyBackward(process, DEPTH).asSequence().toList() shouldHaveSize 1

            application.truncateEventHistory(JournalTestProcman::class.java, now())

            journal.historyBackward(process, DEPTH).asSequence().toList().shouldBeEmpty()
        }
    }

    @Nested inner class
    `truncate the state history` {

        @Test
        fun `of an aggregate`() {
            val repository = StateHistoryTestRepository()
            repository.enableStateHistory()
            start(singleTenantContext("Projects") { add(repository) })
            post(createProject())
            post(addTask())
            repository.loadAggregate(project).readStatesBackward(DEPTH)
                .asSequence().toList() shouldHaveSize 2

            application.truncateStateHistory(HistoryReadingAggregate::class.java, now())

            repository.loadAggregate(project).readStatesBackward(DEPTH)
                .asSequence().toList().shouldBeEmpty()
            withClue("The event history is another one, so it must be kept.") {
                projectEvents() shouldHaveSize 2
            }
        }

        @Test
        fun `of a projection`() {
            val repository = StateHistoryProjectionRepository()
            repository.enableStateHistory()
            start(singleTenantContext("Reports") { add(repository) })
            val id = ProjectionId.newBuilder().setId("projection").build()
            repository.store(repository.create(id))
            val history = repository.history()
            history.historyBackward(id, DEPTH).asSequence().toList() shouldHaveSize 1

            application.truncateStateHistory(TestProjection::class.java, now())

            history.historyBackward(id, DEPTH).asSequence().toList().shouldBeEmpty()
        }

        @Test
        fun `even if the repository does not record the states anymore`() {
            val repository = StateHistoryTestRepository()
            repository.enableStateHistory()
            start(singleTenantContext("Projects") { add(repository) })
            post(createProject())
            val history = repository.history()
            repository.disableStateHistory()

            application.truncateStateHistory(HistoryReadingAggregate::class.java, now())

            history.historyBackward(project, DEPTH).asSequence().toList().shouldBeEmpty()
        }
    }

    @Nested inner class
    `in a multi-tenant context` {

        private val first = tenantId { value = "first" }
        private val second = tenantId { value = "second" }

        @Test
        fun `truncate the histories of every tenant`() {
            startWithTenants()

            application.truncateEventHistory(now())

            projectEvents(first).shouldBeEmpty()
            projectEvents(second).shouldBeEmpty()
        }

        @Test
        fun `truncate the histories of one class for every tenant`() {
            startWithTenants()

            application.truncateEventHistory(HistoryReadingAggregate::class.java, now())

            projectEvents(first).shouldBeEmpty()
            projectEvents(second).shouldBeEmpty()
        }

        private fun startWithTenants() {
            start(multiTenantContext("Projects") { add(HistoryReadingAggregate::class.java) })
            listOf(first, second).forEach { tenant ->
                application.tenantIndex().keep(tenant)
                post(createProject(), tenant)
                projectEvents(tenant) shouldHaveSize 1
            }
        }
    }

    @Test
    fun `not create the tenant index if no multi-tenant context is affected`() {
        val storages = RecordingStorageFactory()
        start(
            singleTenantContext("Projects") { add(HistoryReadingAggregate::class.java) },
            multiTenantContext("Processes") { add(JournalTestPmRepo(journaling = false)) },
            storages = storages
        )

        application.truncateEventHistory(now())
        application.truncateEventHistory(HistoryReadingAggregate::class.java, now())
        application.truncateStateHistory(HistoryReadingAggregate::class.java, now())

        val contexts = storages.contexts.map { it.value }
        contexts shouldNotContain TENANT_CONTEXT
        withClue("The storage of the default index must belong to `$TENANT_CONTEXT`.") {
            application.tenantIndex()
            storages.contexts.map { it.value }.contains(TENANT_CONTEXT) shouldBe true
        }
    }

    @Test
    fun `refuse a class of entities that no context has`() {
        start(singleTenantContext("Processes") { add(JournalTestPmRepo()) })

        val unknown = HistoryReadingAggregate::class.java
        val failures = listOf(
            shouldThrow<IllegalArgumentException> {
                application.truncateEventHistory(unknown, now())
            },
            shouldThrow<IllegalArgumentException> {
                application.truncateStateHistory(unknown, now())
            }
        )

        failures.forEach {
            it.message shouldContain "HistoryReadingAggregate"
        }
    }

    @Test
    fun `refuse to truncate when closed`() {
        start(singleTenantContext("Projects") { add(HistoryReadingAggregate::class.java) })
        application.close()

        val aggregate = HistoryReadingAggregate::class.java
        shouldThrow<IllegalStateException> { application.truncateEventHistory(now()) }
        shouldThrow<IllegalStateException> { application.truncateEventHistory(aggregate, now()) }
        shouldThrow<IllegalStateException> { application.truncateStateHistory(aggregate, now()) }
    }

    /**
     * Starts an application of the given contexts, which uses the given storages.
     */
    private fun start(
        vararg contexts: BoundedContextBuilder,
        storages: StorageFactory = JournalTrackingFactory()
    ) {
        application = application {
            serverEnvironment = serverEnvironment {
                under<Tests> { use(storages) }
            }
            contexts.forEach { add(it) }
        }
    }

    private fun createProject(): CommandMessage = aggCreateProject {
        projectId = project
        name = "Project"
    }

    private fun addTask(): CommandMessage = aggAddTask { projectId = project }

    private fun createProcess(): CommandMessage = pmCreateProject { projectId = process }

    /**
     * Creates an event that the process emitted before the test.
     */
    private fun earlierEvent(): Event =
        TestEventFactory.newInstance(process, javaClass)
            .createEvent(pmProjectCreated { projectId = process })

    /**
     * Posts the command to the context that handles it.
     */
    private fun post(message: CommandMessage, tenant: TenantId? = null) {
        val requests = tenant?.let { TestActorRequestFactory(javaClass, it) }
            ?: TestActorRequestFactory(javaClass)
        val command = requests.command().create(message)
        val context = application.contexts().single { context ->
            command.enclosedTypeName() in context.commandTypes()
        }
        context.commandBus().post(command, noOpObserver())
    }

    /**
     * Loads the aggregate, and reads the events from its history, newest first.
     */
    private fun projectEvents(tenant: TenantId = TenantId.getDefaultInstance()): List<Event> =
        TenantAwareRunner.with(tenant).evaluate {
            load<ProjectId, HistoryReadingAggregate>(project)
                .readEventsBackward(DEPTH)
                .asSequence()
                .toList()
        }

    /**
     * Loads the process manager, and reads the events from its history, newest first.
     */
    private fun processEvents(): List<Event> =
        load<ProcessId, JournalTestProcman>(process)
            .readEventsBackward(DEPTH)
            .asSequence()
            .toList()

    private inline fun <I : Any, reified E : Entity<I, *>> load(id: I): E {
        val repository = application.contexts()
            .flatMap { it.repositories() }
            .single { it.entityClass() == E::class.java }
        @Suppress("UNCHECKED_CAST") // Ensured by the class of the entities.
        return (repository as Repository<I, E>).find(id).orElseThrow()
    }

    private companion object {

        /** The read window wide enough for every case of this spec. */
        private const val DEPTH = 10

        /** The name of the context of the storage with the tenants. */
        private const val TENANT_CONTEXT = "__SYSTEM_TENANTS__"

        private fun now(): Timestamp = currentTime()
    }
}
