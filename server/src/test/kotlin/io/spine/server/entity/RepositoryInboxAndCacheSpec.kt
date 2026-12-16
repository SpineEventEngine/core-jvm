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

package io.spine.server.entity

import com.google.common.collect.ImmutableSet
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.spine.core.Versions
import io.spine.server.BoundedContext
import io.spine.server.BoundedContextBuilder
import io.spine.server.delivery.Inbox
import io.spine.server.delivery.InboxLabel.UPDATE_SUBSCRIBER
import io.spine.server.dispatch.DispatchOutcome
import io.spine.server.entity.given.repository.ProjectEntity
import io.spine.server.type.EventClass
import io.spine.server.type.EventEnvelope
import io.spine.test.entity.Project
import io.spine.test.entity.ProjectId
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Tests the `Inbox` and `RepositoryCache` lifecycle owned by [Repository].
 *
 * Every registered repository has a cache. Only the inbox is optional — a repository
 * gets one just when it [configures][Repository.setupInbox] at least one endpoint.
 */
@DisplayName("`Repository`, as the owner of the `Inbox` and the cache, should")
internal class RepositoryInboxAndCacheSpec {

    private lateinit var context: BoundedContext

    /**
     * Closes the context, if the test built one.
     *
     * Closing the context closes the repositories registered with it, and the environment
     * the context was built with.
     */
    @AfterEach
    fun closeContext() {
        if (::context.isInitialized) {
            context.close()
        }
    }

    /**
     * Builds the context with the given repository.
     */
    private fun <R : Repository<*, *>> register(repo: R): R {
        context = BoundedContextBuilder.assumingTests()
            .add(repo)
            .build()
        return repo
    }

    @Test
    fun `create a cache, but no inbox, for a repository configuring no endpoints`() {
        val repo = register(NoEndpointsRepository())

        shouldNotThrowAny { repo.exposedCache() }

        val error = shouldThrow<IllegalStateException> { repo.exposedInbox() }
        error.message shouldContain "has no `Inbox`"
    }

    @Test
    fun `create both for a repository configuring an endpoint`() {
        val repo = register(WithEndpointRepository())

        shouldNotThrowAny { repo.exposedInbox() }
        shouldNotThrowAny { repo.exposedCache() }
    }

    @Test
    fun `treat an absent cache as an initialization error`() {
        // `registerWith()` is what creates the cache, and this repository is not registered.
        val error = shouldThrow<IllegalStateException> { NoEndpointsRepository().exposedCache() }
        error.message shouldContain "has no cache"
    }

    @Test
    fun `name a nested class of the repository in the errors`() {
        val repo = NestedRepository()
        val name = "(class: `io.spine.server.entity.RepositoryInboxAndCacheSpec.NestedRepository`)"

        shouldThrow<IllegalStateException> { repo.exposedCache() }.message shouldContain name
        shouldThrow<IllegalStateException> { repo.exposedInbox() }.message shouldContain name
        shouldThrow<IllegalStateException> { repo.exposedContext() }.message shouldContain name
    }

    @Test
    fun `not fail the registration of a repository dispatching no messages by default`() {
        // `NoEndpointsRepository` does not override `checkDispatchesMessages()`,
        // so the no-op default of `Repository` applies.
        shouldNotThrowAny { register(NoEndpointsRepository()) }
    }

    @Test
    fun `store and load through the cache of an event-dispatching repository with no inbox`() {
        val repo = register(NoInboxDispatchingRepository())

        val id = ProjectId.newBuilder()
            .setId("no-inbox")
            .build()
        val entity = repo.create(id)
        val state = entity.state()
            .toBuilder()
            .setId(id)
            .build()
        TestTransaction.injectState(entity, state, Versions.zero())

        repo.store(entity)

        repo.find(id).isPresent shouldBe true
        repo.loadOrCreate(id).state() shouldBe state
    }

    private class NestedRepository : NoEndpointsRepository() {

        /** Exposes the `protected` accessor to this test. */
        fun exposedContext(): BoundedContext = context()
    }
}

/**
 * A repository that leaves the [Inbox.Builder] untouched, and so gets no inbox.
 *
 * This is the shape of every plain record-based repository.
 */
private open class NoEndpointsRepository
    : AbstractEntityRepository<ProjectId, ProjectEntity, Project>() {

    /** Exposes the `protected` accessor to this test. */
    fun exposedInbox(): Inbox<ProjectId> = inbox()

    /** Exposes the `protected` accessor to this test. */
    fun exposedCache(): RepositoryCache<ProjectId, ProjectEntity> = cache()
}

/**
 * A repository that adds an endpoint, and so gets both an inbox and a cache.
 */
private class WithEndpointRepository : NoEndpointsRepository() {

    override fun setupInbox(builder: Inbox.Builder<ProjectId>) {
        builder.addEventEndpoint(UPDATE_SUBSCRIBER) {
            error("This endpoint is never reached in this test.")
        }
    }
}

/**
 * An [EventDispatchingRepository] that adds no inbox endpoints, and so has a cache
 * but no inbox.
 *
 * `ProcessManagerRepository` and `ProjectionRepository` — the only two subclasses in the
 * framework — both add endpoints unconditionally, so this stub is the only way to check
 * that [Repository.store] and [Repository.findOrCreate] serve an inbox-less repository
 * through its cache.
 */
private class NoInboxDispatchingRepository
    : EventDispatchingRepository<ProjectId, ProjectEntity, Project>() {

    override fun messageClasses(): ImmutableSet<EventClass> = ImmutableSet.of()

    override fun dispatchTo(ids: Set<ProjectId>, event: EventEnvelope): DispatchOutcome =
        error("This repository dispatches nothing in this test.")

    /** Exposes the `protected` accessor to this test. */
    fun loadOrCreate(id: ProjectId): ProjectEntity = findOrCreate(id)
}
