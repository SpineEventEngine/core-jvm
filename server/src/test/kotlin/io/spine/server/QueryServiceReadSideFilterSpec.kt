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

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.types.shouldBeInstanceOf
import io.spine.client.Query
import io.spine.client.QueryResponse
import io.spine.core.Ack
import io.spine.core.ErrorCase.INTERNAL_ERROR
import io.spine.grpc.MemoizingObserver
import io.spine.grpc.StreamObservers.memoizingObserver
import io.spine.protobuf.AnyPacker
import io.spine.server.given.ProjectFilterProbe
import io.spine.server.given.RequestEventMonitor
import io.spine.server.given.addingToName
import io.spine.server.given.errorCase
import io.spine.server.given.failingOnProject
import io.spine.server.given.hidingProject
import io.spine.server.stand.ReadSideFilter
import io.spine.server.stand.ReadSideOperation
import io.spine.system.server.event.QueryExecutionFailed
import io.spine.test.aggregate.AggProject
import io.spine.test.aggregate.ProjectId
import io.spine.testing.client.TestActorRequestFactory
import io.spine.testing.logging.mute.MuteLogging
import io.spine.testing.server.testApplication
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@MuteLogging
@DisplayName("`QueryService`, given read-side filters, should")
internal class QueryServiceReadSideFilterSpec {

    private val requests = TestActorRequestFactory(javaClass)
    private val monitor = RequestEventMonitor()
    private val hidden = ProjectId.generate()
    private val shown = ProjectId.generate()
    private var application: Application? = null
    private lateinit var context: BoundedContext
    private lateinit var service: QueryService

    @AfterEach
    fun closeApplication() {
        application?.close()
    }

    @Test
    fun `leave out the entity states that a filter of the context removes`() {
        serve(ofContext = listOf(hidingProject(hidden)))
        create(hidden, shown)

        read().map { it.id } shouldContainExactly listOf(shown)
    }

    @Test
    fun `leave out the entity states that a filter of the application removes`() {
        serve(ofApplication = listOf(hidingProject(hidden)))
        create(hidden, shown)

        read().map { it.id } shouldContainExactly listOf(shown)
    }

    @Test
    fun `apply the filters of the context, and then the filters of the application`() {
        serve(
            ofContext = listOf(addingToName("context")),
            ofApplication = listOf(addingToName("+application"))
        )
        create(shown)

        read().single().name shouldBe "context+application"
    }

    @Test
    fun `tell the filters of both places the query and the context that supplies the states`() {
        val ofContext = ProjectFilterProbe()
        val ofApplication = ProjectFilterProbe()
        serve(ofContext = listOf(ofContext), ofApplication = listOf(ofApplication))
        create(shown)
        val query = projectsQuery()

        execute(query).error.shouldBeNull()

        listOf(ofContext, ofApplication).forEach { probe ->
            val call = probe.contexts.single()
            val read = call.operation.shouldBeInstanceOf<ReadSideOperation.QueryExecution>()
            read.query shouldBe query
            call.actorContext shouldBe query.context
            call.producingContext shouldBe context.name()
            call.enclosingAppQuery.shouldBeNull()
        }
    }

    @Test
    fun `answer a failure of a filter with the internal error, and record it`() {
        serve(ofContext = listOf(failingOnProject(hidden)))
        create(hidden, shown)
        val query = projectsQuery()

        val response = execute(query)

        response.responses().shouldBeEmpty()
        response.error.shouldNotBeNull().errorCase() shouldBe INTERNAL_ERROR
        monitor.single<QueryExecutionFailed>().id shouldBe query.id
    }

    @Nested inner class
    `leave to the 'Stand' of the context` {

        @Test
        fun `a query that comes to it directly, which passes only the filters of the context`() {
            serve(
                ofContext = listOf(addingToName("context")),
                ofApplication = listOf(addingToName("+application"))
            )
            create(shown)
            val observer = memoizingObserver<QueryResponse>()

            context.stand().execute(projectsQuery(), observer)

            observer.projects().single().name shouldBe "context"
        }

        @Test
        fun `a query of an entity of the context, which passes only the filters of the context`() {
            serve(
                ofContext = listOf(hidingProject(hidden)),
                ofApplication = listOf(hidingProject(shown))
            )
            create(hidden, shown)
            val observer = memoizingObserver<QueryResponse>()

            context.stand().executeFromInside(projectsQuery(), observer)

            observer.projects().map { it.id } shouldContainExactly listOf(shown)
        }

        @Test
        fun `a failure of a filter on a query of an entity of the context`() {
            serve(ofContext = listOf(failingOnProject(hidden)))
            create(hidden)

            shouldThrow<IllegalStateException> {
                context.stand().executeFromInside(projectsQuery(), memoizingObserver())
            }
        }
    }

    /**
     * Creates the application of one context of projects with the given filters, and
     * the service that serves its queries.
     */
    private fun serve(
        ofContext: List<ReadSideFilter<*>> = listOf(),
        ofApplication: List<ReadSideFilter<*>> = listOf()
    ) {
        val projects = BoundedContextBuilder.assumingTests()
            .add(Given.ProjectAggregateRepository())
            .addEventDispatcher(monitor)
        ofContext.forEach { projects.addReadSideFilter(it) }
        val app = testApplication {
            add(projects)
            ofApplication.forEach { addReadSideFilter(it) }
        }
        application = app
        context = app.contexts().single()
        service = QueryService.of(app)
    }

    /**
     * Creates the projects with the given IDs.
     */
    private fun create(vararg ids: ProjectId) {
        ids.forEach { id ->
            val command = requests.createCommand(Given.CommandMessage.createProject(id))
            val observer = memoizingObserver<Ack>()
            context.commandBus().post(command, observer)
            observer.firstResponse().status.hasOk() shouldBe true
        }
    }

    private fun projectsQuery(): Query = requests.query().all(AggProject::class.java)

    private fun execute(query: Query): MemoizingObserver<QueryResponse> {
        val observer = memoizingObserver<QueryResponse>()
        service.read(query, observer)
        return observer
    }

    /**
     * Reads all the projects through the service, expecting the call to succeed.
     */
    private fun read(): List<AggProject> = execute(projectsQuery()).projects()
}

/**
 * Obtains the states of the projects of the only response, asserting that the call
 * did not fail.
 */
private fun MemoizingObserver<QueryResponse>.projects(): List<AggProject> {
    error.shouldBeNull()
    return firstResponse().messageList.map { AnyPacker.unpack(it.state, AggProject::class.java) }
}
