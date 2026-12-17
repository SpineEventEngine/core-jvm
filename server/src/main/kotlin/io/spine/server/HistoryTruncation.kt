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
import io.spine.core.TenantId
import io.spine.server.entity.AbstractEntity
import io.spine.server.entity.AbstractEntityRepository
import io.spine.server.entity.Entity
import io.spine.server.entity.Repository
import io.spine.server.entity.SignalDispatchingEntity
import io.spine.server.entity.SignalDispatchingRepository
import io.spine.server.tenant.TenantAwareRunner
import io.spine.type.sourceName
import io.spine.util.runAll

/**
 * Truncates the histories of the entities of the given contexts.
 *
 * In a multi-tenant context, truncates the history of each tenant.
 *
 * A failure to truncate one history does not prevent truncating the others. Once all of them
 * are tried, the first failure is thrown, with the later ones suppressed.
 *
 * Skips the contexts that are closed, as they have no repositories anymore.
 *
 * @param contexts The contexts which have the repositories of the entities.
 * @param loadTenants Obtains the tenants of the multi-tenant contexts. Called only if the history
 *   to truncate belongs to a multi-tenant context.
 */
internal class HistoryTruncation(
    private val contexts: List<BoundedContext>,
    loadTenants: () -> Set<TenantId>
) {

    private val tenants: Set<TenantId> by lazy(loadTenants)

    /**
     * Deletes the events created before the given time from every event history which
     * the repositories of the contexts maintain.
     *
     * Skips the repositories that do not maintain the event history, so that no storage
     * is created for them.
     */
    fun truncateEvents(olderThan: Timestamp) {
        val steps = targets<SignalDispatchingRepository<*, *, *>>()
            .filter { it.repository.isEventHistoryEnabled() }
            .map { target ->
                // The tenants are read when the step runs. So if reading them fails,
                // the histories in the single-tenant contexts are truncated anyway.
                Runnable { target.forEachTenant { it.truncateEventHistory(olderThan) } }
            }
        runEach(steps)
    }

    /**
     * Deletes the events created before the given time from the event history of
     * the entities of the given class.
     *
     * @throws IllegalArgumentException If no open context has a repository of such entities.
     */
    fun truncateEvents(
        entityClass: Class<out SignalDispatchingEntity<*, *, *>>,
        olderThan: Timestamp
    ) {
        val target = targetFor<SignalDispatchingRepository<*, *, *>>(entityClass)
        target.forEachTenant { it.truncateEventHistory(olderThan) }
    }

    /**
     * Deletes the states recorded before the given time from the state history of
     * the entities of the given class.
     *
     * @throws IllegalArgumentException If no open context has a repository of such entities.
     */
    fun truncateStates(entityClass: Class<out AbstractEntity<*, *>>, olderThan: Timestamp) {
        val target = targetFor<AbstractEntityRepository<*, *, *>>(entityClass)
        target.forEachTenant { it.truncateStateHistory(olderThan) }
    }

    /**
     * Obtains the repositories of the type [R] from all the contexts.
     */
    private inline fun <reified R : Repository<*, *>> targets(): List<Target<R>> =
        contexts.flatMap { context ->
            context.repositories()
                .filterIsInstance<R>()
                .map { Target(context, it) }
        }

    /**
     * Finds the repository of the type [R] which manages the entities of the given class.
     */
    private inline fun <reified R : Repository<*, *>> targetFor(
        entityClass: Class<out Entity<*, *>>
    ): Target<R> {
        val target = targets<R>().find { it.repository.entityClass() == entityClass }
        return requireNotNull(target) {
            "No open Bounded Context of the application has a repository of the entities" +
                    " of the class `${entityClass.sourceName()}`."
        }
    }

    /**
     * Performs the given action on the repository: for each tenant in a multi-tenant
     * context, and once in a single-tenant one.
     */
    private fun <R : Repository<*, *>> Target<R>.forEachTenant(action: (R) -> Unit) {
        val step = Runnable { action(repository) }
        if (!context.isMultiTenant) {
            step.run()
            return
        }
        runEach(tenants.map { tenant ->
            Runnable { TenantAwareRunner.with(tenant).run(step) }
        })
    }
}

/**
 * A repository, and the context it belongs to.
 */
private class Target<R : Repository<*, *>>(
    val context: BoundedContext,
    val repository: R
)

/**
 * Runs all the steps even if some of them fail, and then throws the first failure, with
 * the later ones suppressed.
 */
@Suppress("SpreadOperator") // The copy is cheap next to the storage operations.
private fun runEach(steps: List<Runnable>) = runAll(*steps.toTypedArray())
