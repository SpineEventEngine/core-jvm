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

package io.spine.system.server

import io.spine.annotation.Internal
import io.spine.server.BoundedContext
import io.spine.server.BoundedContextBuilder
import io.spine.server.delivery.CatchUpRepository
import io.spine.server.delivery.ShardMaintenanceRepository
import io.spine.server.trace.TracerFactory

/**
 * An implementation of [BoundedContext] used for the System domain.
 *
 * Orchestrates the system entities that serve the goal of monitoring, auditing, and debugging
 * the domain-specific entities. It also runs the catch-up of the projections
 * of the associated Bounded Context.
 *
 * Each [BoundedContext] has an associated `SystemContext`. The system entities
 * describe the meta information about the domain entities of the associated [BoundedContext].
 * A system bounded context does NOT have an associated bounded context.
 *
 * The framework users should not access a System Bounded Context directly.
 * Programmers extending the framework should see [SystemClient] for the front-facing API
 * of the System bounded context.
 *
 * @see SystemClient
 * @see BoundedContext
 */
@Internal
public class SystemContext private constructor(
    builder: BoundedContextBuilder
) : BoundedContext(builder) {

    /**
     * The configuration of this System context.
     */
    internal val config: SystemConfig = builder.systemSettings().freeze()

    /**
     * The domain context served by this System context.
     *
     * Remains `null` until the domain context is built.
     */
    private var domain: BoundedContext? = null

    /**
     * Registers the repositories of the system entities.
     *
     * The repositories of the catch-up and shard maintenance processes are always
     * registered. Together, they perform the catch-up of the projections of
     * the associated domain context.
     */
    private fun registerRepositories(commandLog: CommandLogRepository) {
        register(CatchUpRepository())
        register(ShardMaintenanceRepository())
        if (config.includeCommandLog()) {
            register(commandLog)
        }
    }

    private fun registerTracing(factory: TracerFactory) {
        val observer = TraceEventObserver(spec(), factory)
        registerEventDispatcher(observer)
    }

    /**
     * Creates a client for this context.
     *
     * The resulting [SystemClient] is the way for the domain context to access its system
     * counterpart.
     *
     * @return A new instance of [SystemClient].
     */
    public fun createClient(): SystemClient = DefaultSystemClient(this)

    /**
     * Obtains the client of the System context of this one.
     *
     * Since the System context does not have an associated System context of its own,
     * the method returns a [NoOpSystemClient] instance.
     */
    override fun systemClient(): NoOpSystemClient = NoOpSystemClient.INSTANCE

    /**
     * Tells this context which domain context it serves.
     *
     * The builder of the domain context calls this method once that context is built.
     *
     * This method is `public` because the builder of the domain context
     * belongs to another package.
     *
     * @throws IllegalStateException If the domain context is already set.
     */
    public fun attachDomain(domain: BoundedContext) {
        check(this.domain == null) {
            "The System context `$this` already serves the domain context `${this.domain}`," +
                    " and cannot serve `$domain`."
        }
        this.domain = domain
    }

    /**
     * Returns the domain context this System context serves.
     *
     * @throws IllegalStateException If this System context does not know its domain
     *   context yet.
     */
    override fun domainContext(): BoundedContext =
        checkNotNull(domain) {
            "The System context `$this` does not know its domain context yet."
        }

    public companion object {

        /**
         * Creates a new instance of `SystemContext` from the given [BoundedContextBuilder].
         *
         * @param builder The configuration of the instance to create.
         * @return A new `SystemContext`.
         */
        @JvmStatic
        public fun newInstance(builder: BoundedContextBuilder): SystemContext {
            val commandLog = CommandLogRepository()
            val result = SystemContext(builder)
            // Registers the buses with the context, as a domain context does,
            // before the repositories are added.
            result.init()
            result.registerRepositories(commandLog)
            val tracerFactory = builder.tracerFactory
            if (tracerFactory != null) {
                result.registerTracing(tracerFactory)
            }
            return result
        }
    }
}
