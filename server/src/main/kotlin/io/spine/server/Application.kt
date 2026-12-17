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

import com.google.errorprone.annotations.CanIgnoreReturnValue
import com.google.protobuf.Timestamp
import io.spine.server.app.ApplicationLog
import io.spine.server.app.DefaultLog
import io.spine.server.entity.AbstractEntity
import io.spine.server.entity.SignalDispatchingEntity
import io.spine.server.integration.ThirdPartyContext
import io.spine.server.query.AppQueryHandler
import io.spine.server.query.AppQueryHandlers
import io.spine.server.stand.ReadSideFilter
import io.spine.server.stand.ReadSideFilters
import io.spine.server.tenant.DefaultTenantStorage
import io.spine.server.tenant.TenantIndex
import io.spine.util.runAll
import io.spine.util.withSuppressed

/**
 * The application made of Bounded Contexts that run on the technologies
 * of one [ServerEnvironment].
 *
 * Holds what the contexts of the application share: the environment, the contexts
 * themselves, the index of the tenants that the application serves, and the [log]
 * of the problems that concern none of the contexts.
 *
 * An application is created with a [Builder], which builds its contexts. In Kotlin:
 * ```
 * val application = application {
 *     serverEnvironment = environment
 *     add(singleTenantContext("Users") { add(UserRepository()) })
 *     add(singleTenantContext("Tasks") { add(TaskRepository()) })
 * }
 * ```
 * In Java:
 * ```
 * var application = Application.newBuilder()
 *         .setServerEnvironment(environment)
 *         .add(BoundedContext.singleTenant("Users").add(new UserRepository()))
 *         .add(BoundedContext.singleTenant("Tasks").add(new TaskRepository()))
 *         .build();
 * ```
 *
 * ## Contexts
 *
 * The Bounded Contexts of an application work together: they share one `Delivery`, one
 * transport, and one storage factory. So each context of the application must have a name
 * of its own, and serve entity state types of its own. A command has one handler in
 * an application, so each context must also handle command types of its own. The [Builder]
 * checks all three before building any context: it throws [DuplicateContextNameException] on
 * a repeated name, [DuplicateEntityStateException] on a state type that two contexts serve,
 * and [DuplicateCommandHandlerException] on a command type that two contexts handle.
 *
 * The contexts of an application are the ones given to its builder. A context cannot join
 * an application afterwards.
 *
 * ## Third-party contexts
 *
 * A [ThirdPartyContext] added to the builder emits the events of an external system into
 * the contexts of the application. It serves no requests, so it is not one of the [contexts],
 * and the services of the application do not see it. Its name is the producer of its events,
 * so the [Builder] checks its name against the names of the contexts. An application of
 * third-party contexts alone is refused: it needs at least one Bounded Context.
 *
 * ## Application Queries
 *
 * An [AppQueryHandler] [added][Builder.add] to the builder executes the Application Queries
 * of one type: the reads that the application declares itself. A handler may read from
 * several Bounded Contexts, so it is added to the application, and not to a context.
 * An Application Query has one handler in an application, so the [Builder] throws
 * [DuplicateAppQueryHandlerException] if two handlers execute the queries of one type.
 *
 * ## Read-side filters
 *
 * A [ReadSideFilter] [added][Builder.addReadSideFilter] to the builder handles the messages
 * that the gRPC services of the application return to readers, whichever Bounded Context
 * supplies them. It also handles the responses of Application Queries.
 *
 * ## Histories of entities
 *
 * The repositories of aggregates record the events that their aggregates emit. A repository of
 * process managers can [do the same][io.spine.server.procman.ProcessManagerRepository], and any
 * repository of entities can record the [states][io.spine.server.entity.AbstractEntityRepository]
 * of its entities. These histories grow until the application truncates them.
 * So an application that runs in production should do it periodically. In Kotlin:
 * ```
 * application.truncateEventHistory(olderThan = yearAgo)
 * application.truncateStateHistory(Order::class.java, olderThan = monthAgo)
 * ```
 * In Java:
 * ```
 * application.truncateEventHistory(yearAgo);
 * application.truncateStateHistory(Order.class, monthAgo);
 * ```
 *
 * ## Closing
 *
 * [Closing][close] the application closes its third-party contexts, then its Bounded Contexts,
 * then its tenant index, and then its [ServerEnvironment]. A [Server] that serves
 * the application leaves it open when the server shuts down, since several servers may serve
 * one application. So shut down the servers first, and then close the application.
 */
public class Application private constructor(

    /**
     * The environment that provides the technologies to the contexts of the application.
     */
    private val environment: ServerEnvironment,

    /**
     * The contexts of the application.
     */
    private val registry: ContextRegistry,

    /**
     * The third-party contexts of the application, in the order of adding.
     */
    private val thirdParty: List<ThirdPartyContext>,

    /**
     * The index of tenants [set][Builder.setTenantIndex] when the application was built,
     * or `null` if none was set.
     *
     * See [tenantIndex] for the lifecycle of this property.
     */
    private var index: TenantIndex?,

    /**
     * The log of the issues that concern none of the contexts of the application.
     */
    private val log: ApplicationLog,

    /**
     * The read-side parts of the application: its read-side filters, and the handlers of
     * its Application Queries.
     */
    private val readSide: ReadSide
) : Closeable {

    /**
     * Tells if the application is open.
     */
    @Volatile
    private var open = true

    /**
     * The read-side filters of the application, which its gRPC services apply after
     * the filters of the Bounded Context that serves a request.
     */
    @get:JvmName("readSideFilters")
    internal val readSideFilters: ReadSideFilters
        get() = readSide.filters

    /**
     * The handlers of the Application Queries of the application.
     */
    internal val appQueryHandlers: AppQueryHandlers
        get() = readSide.appQueryHandlers

    /**
     * Obtains the Bounded Contexts of the application, in the order of their building.
     *
     * The contexts that are closed stay in the list. The [third-party contexts][ThirdPartyContext]
     * are not in the list.
     */
    public fun contexts(): List<BoundedContext> = registry.all()

    /**
     * Obtains the index of tenants served by the multi-tenant Bounded Contexts
     * of the application.
     *
     * Unless the index is [set][Builder.setTenantIndex] when the application is built,
     * the default one is created on the first call to this method, and kept for the later
     * ones, which all return it. It keeps the tenants with the storage factory of
     * the [ServerEnvironment] of the application.
     *
     * The index is created on demand so that an application of single-tenant contexts,
     * which never calls this method, creates no storage for the tenants.
     *
     * [Closing][close] the application closes the index it has, if any, and releases it.
     *
     * @throws IllegalStateException If the application is closed.
     */
    @Synchronized
    public fun tenantIndex(): TenantIndex {
        check(open) { "The application is closed, so it has no tenant index." }
        return index ?: DefaultTenantStorage(environment.storageFactory()).also { index = it }
    }

    /**
     * Obtains the log of the issues that concern none of the Bounded Contexts
     * of the application.
     *
     * The gRPC services of the application write there when they refuse a request before
     * it reaches a Bounded Context, and when they refuse or fail an Application Query,
     * which no Bounded Context serves. The application may write its own records too.
     *
     * Unless another log is [set][Builder.setApplicationLog] when the application is built,
     * the records are written with Spine Logging.
     */
    public fun log(): ApplicationLog = log

    /**
     * Truncates the event histories of all the aggregates and process managers of
     * the application, deleting the events created before the given time.
     *
     * The repositories of process managers that do not
     * [record][io.spine.server.procman.ProcessManagerRepository.recordEventHistory] the event
     * history are skipped. If such a repository recorded it earlier, call the function that
     * takes the class of the process managers.
     *
     * In a multi-tenant Bounded Context, the histories of all the tenants from
     * the [tenant index][tenantIndex] are truncated. The contexts that are closed are skipped.
     *
     * The function returns when the events are deleted, which may take long for large histories.
     * If truncating one of the histories fails, the others are truncated anyway. Then the first
     * failure is thrown, with the later ones suppressed.
     *
     * ## Choosing the time
     *
     * An entity that reads its event history does not find the deleted events there.
     * The double-dispatch guard of an aggregate does not find them either, if the repository
     * [uses][io.spine.server.aggregate.AggregateRepository.useDoubleDispatchGuard] the guard.
     * The guard looks for a repeated signal among a number of the latest events, however old
     * they are. All of them may be older than the given time if the aggregate is rarely used.
     * The guard then does not recognize a signal that the aggregate has already handled.
     *
     * @param olderThan Only the events created strictly before this time are deleted.
     * @throws IllegalStateException If the application is closed.
     */
    public fun truncateEventHistory(olderThan: Timestamp) {
        historyTruncation().truncateEvents(olderThan)
    }

    /**
     * Truncates the event history of the aggregates or process managers of the given class,
     * deleting the events created before the given time.
     *
     * Works even if the repository of the process managers does not record the event
     * history now, because it may have been recorded earlier.
     *
     * In a multi-tenant Bounded Context, the histories of all the tenants from
     * the [tenant index][tenantIndex] are truncated. If it fails for one of the tenants,
     * the histories of the others are truncated anyway. Then the first failure is thrown, with
     * the later ones suppressed.
     *
     * Before choosing the time, see the documentation of the function that truncates
     * all the event histories.
     *
     * @param entityClass The class of the aggregates or process managers.
     * @param olderThan Only the events created strictly before this time are deleted.
     * @throws IllegalArgumentException If no open Bounded Context of the application has
     *   the entities of the given class.
     * @throws IllegalStateException If the application is closed.
     */
    public fun truncateEventHistory(
        entityClass: Class<out SignalDispatchingEntity<*, *, *>>,
        olderThan: Timestamp
    ) {
        historyTruncation().truncateEvents(entityClass, olderThan)
    }

    /**
     * Truncates the state history of the entities of the given class, deleting the states
     * recorded before the given time.
     *
     * Works even if the repository of the entities does not
     * [record][io.spine.server.entity.AbstractEntityRepository.recordStateHistory] the state
     * history now, because it may have been recorded earlier.
     *
     * In a multi-tenant Bounded Context, the histories of all the tenants from
     * the [tenant index][tenantIndex] are truncated. If it fails for one of the tenants,
     * the histories of the others are truncated anyway. Then the first failure is thrown, with
     * the later ones suppressed.
     *
     * The state that an entity had at the given time may be deleted too, if it was recorded
     * earlier. So choose the time with a margin if the entities look up their past states.
     *
     * @param entityClass The class of the entities.
     * @param olderThan Only the states recorded strictly before this time are deleted.
     * @throws IllegalArgumentException If no open Bounded Context of the application has
     *   the entities of the given class.
     * @throws IllegalStateException If the application is closed.
     */
    public fun truncateStateHistory(
        entityClass: Class<out AbstractEntity<*, *>>,
        olderThan: Timestamp
    ) {
        historyTruncation().truncateStates(entityClass, olderThan)
    }

    private fun historyTruncation(): HistoryTruncation {
        check(open) { "The application is closed, so its histories cannot be truncated." }
        return HistoryTruncation(contexts()) { tenantIndex().all() }
    }

    override fun isOpen(): Boolean = open

    /**
     * Closes the third-party contexts of the application, then its Bounded Contexts, then
     * its tenant index, and then its [ServerEnvironment].
     *
     * The third-party contexts are closed in the reverse order of adding, and the Bounded
     * Contexts in the reverse order of their building. Each part is closed even if closing
     * another one fails, even with an [Error]; then the first failure is thrown, with the later
     * ones suppressed.
     *
     * Does nothing if the application is already closed.
     */
    override fun close() {
        val closingIndex = synchronized(this) {
            if (!open) {
                return
            }
            open = false
            index.also { index = null }
        }
        runAll(
            { thirdParty.closeOpenReversed() },
            { registry.closeAll() },
            { closingIndex?.closeIfOpen() },
            { environment.closeIfOpen() }
        )
    }

    override fun toString(): String =
        "Application of " + contexts().joinToString { "`${it.name().value}`" }

    /**
     * The builder of an [Application].
     *
     * An application needs a [ServerEnvironment], and at least one Bounded Context.
     * It may also have [third-party contexts][ThirdPartyContext].
     */
    @ServerDsl
    public class Builder internal constructor() {

        private var environment: ServerEnvironment? = null

        private var index: TenantIndex? = null

        private var log: ApplicationLog? = null

        /**
         * The builders of the contexts, in the order of adding.
         */
        private val contexts = mutableListOf<BoundedContextBuilder>()

        /**
         * The third-party contexts, in the order of adding.
         */
        private val thirdParty = mutableListOf<ThirdPartyContext>()

        /**
         * The read-side filters of the application, in the order of adding.
         */
        private val readSideFilters = mutableListOf<ReadSideFilter<*>>()

        /**
         * The handlers of Application Queries, in the order of adding.
         */
        private val appQueryHandlers = mutableListOf<AppQueryHandler<*, *>>()

        private var built = false

        /**
         * The environment that provides the technologies to the contexts of the application.
         *
         * This property is for the [application] DSL. Java code calls [setServerEnvironment].
         */
        @get:JvmSynthetic
        @set:JvmSynthetic
        @set:JvmName("assignServerEnvironment")
        public var serverEnvironment: ServerEnvironment?
            get() = environment
            set(value) {
                setServerEnvironment(requireNotNull(value) {
                    "The server environment of an application cannot be `null`."
                })
            }

        /**
         * The index of the tenants of the application.
         *
         * This property is for the [application] DSL. Java code calls [setTenantIndex].
         */
        @get:JvmSynthetic
        @set:JvmSynthetic
        @set:JvmName("assignTenantIndex")
        public var tenantIndex: TenantIndex?
            get() = index
            set(value) {
                setTenantIndex(requireNotNull(value) {
                    "The tenant index of an application cannot be `null`."
                })
            }

        /**
         * The log of the problems that concern none of the contexts of the application.
         *
         * This property is for the [application] DSL. Java code calls [setApplicationLog].
         */
        @get:JvmSynthetic
        @set:JvmSynthetic
        @set:JvmName("assignApplicationLog")
        public var applicationLog: ApplicationLog?
            get() = log
            set(value) {
                setApplicationLog(requireNotNull(value) {
                    "The log of an application cannot be `null`."
                })
            }

        /**
         * Sets the environment that provides the technologies to the contexts
         * of the application.
         *
         * The application owns the environment, and closes it when the application is closed.
         *
         * @return This builder, for call chaining.
         */
        @CanIgnoreReturnValue
        public fun setServerEnvironment(environment: ServerEnvironment): Builder {
            checkNotBuilt()
            this.environment = environment
            return this
        }

        /**
         * Sets the index of tenants served by the multi-tenant Bounded Contexts
         * of the application.
         *
         * If not set, the application creates the default index, which keeps the tenants
         * with the storage factory of the [ServerEnvironment].
         *
         * The application closes the index when the application is closed.
         *
         * @return This builder, for call chaining.
         */
        @CanIgnoreReturnValue
        public fun setTenantIndex(index: TenantIndex): Builder {
            checkNotBuilt()
            this.index = index
            return this
        }

        /**
         * Sets the log of the problems that concern none of the Bounded Contexts
         * of the application.
         *
         * If not set, the application writes the records with Spine Logging.
         *
         * @return This builder, for call chaining.
         * @see Application.log
         */
        @CanIgnoreReturnValue
        public fun setApplicationLog(log: ApplicationLog): Builder {
            checkNotBuilt()
            this.log = log
            return this
        }

        /**
         * Adds the builder of a Bounded Context to the application.
         *
         * The context is built when the application is [built][build].
         *
         * @return This builder, for call chaining.
         */
        @CanIgnoreReturnValue
        public fun add(context: BoundedContextBuilder): Builder {
            checkNotBuilt()
            contexts.add(context)
            return this
        }

        /**
         * Adds a context that represents a part of a third-party system.
         *
         * Once the application is [built][build], the context can emit events into
         * the Bounded Contexts of the application.
         *
         * @return This builder, for call chaining.
         * @throws IllegalStateException If another application has the context.
         */
        @CanIgnoreReturnValue
        public fun add(context: ThirdPartyContext): Builder {
            checkNotBuilt()
            checkNotAttached(context)
            thirdParty.add(context)
            return this
        }

        /**
         * Adds the handler that executes the Application Queries of one type.
         *
         * The `QueryService` of the application passes the queries of the type to
         * the handler. An application has one handler for a type: if two handlers of one
         * type are added, [build] fails.
         *
         * @return This builder, for call chaining.
         */
        @CanIgnoreReturnValue
        public fun add(handler: AppQueryHandler<*, *>): Builder {
            checkNotBuilt()
            appQueryHandlers.add(handler)
            return this
        }

        /**
         * Adds a filter for the messages that the gRPC services of the application return
         * to readers.
         *
         * The filter handles the entity states that the services return to queries, and
         * the entity states and events that they deliver to subscriptions. The filter gets
         * a message after the filters of the Bounded Context that serves the request.
         * The filters of one message type run in the order of adding.
         *
         * The filter also handles the responses of Application Queries. It does not handle
         * the entity states that the handler of an Application Query reads: the filters of
         * the Bounded Contexts that serve those reads do.
         *
         * The filter does not handle what a process manager reads with `select()`.
         * The filters of the Bounded Context of the process manager handle those reads.
         *
         * @return This builder, for call chaining.
         */
        @CanIgnoreReturnValue
        public fun addReadSideFilter(filter: ReadSideFilter<*>): Builder {
            checkNotBuilt()
            readSideFilters.add(filter)
            return this
        }

        /**
         * Creates the application, and builds its Bounded Contexts in the order of adding.
         *
         * Before building any context, checks that no two contexts have one name, or the name
         * of the System context of another one, that no two contexts serve one entity
         * state type, and that no two contexts handle commands of one type. The names of
         * the third-party contexts are checked against the names of the Bounded Contexts.
         * Also checks that no two handlers execute the Application Queries of one type. If
         * building a context fails, closes the contexts built before it.
         *
         * Once the Bounded Contexts are built, attaches the third-party contexts to
         * the transport of the server environment. The environment is asked for its transport
         * only if there are third-party contexts, as each Bounded Context may have a transport
         * of its own.
         *
         * @throws IllegalStateException If the server environment is not set, if no Bounded
         *   Context is added, if the environment is closed, if another application owns it,
         *   if another application has one of the third-party contexts, or if there are
         *   third-party contexts, and the environment has no transport for them.
         * @throws DuplicateContextNameException If two contexts, third-party ones included, have
         *   one name, or a context has the name of the System context of another one.
         * @throws DuplicateEntityStateException If two contexts have repositories of one
         *   entity state type.
         * @throws DuplicateCommandHandlerException If two contexts handle commands of one type.
         * @throws DuplicateAppQueryHandlerException If two handlers execute the Application
         *   Queries of one type.
         */
        public fun build(): Application {
            checkNotBuilt()
            val environment = checkNotNull(environment) {
                "The server environment of the application is not set."
            }
            check(contexts.isNotEmpty()) {
                "The application has no Bounded Contexts. Please add at least one."
            }
            check(environment.isOpen) {
                "The server environment of the application is closed."
            }
            thirdParty.forEach { checkNotAttached(it) }
            checkUnique(contexts, thirdParty.map { it.name })
            val handlers = AppQueryHandlers.of(appQueryHandlers)
            // Before building, so that an environment with no transport builds no context.
            val transport = if (thirdParty.isEmpty()) null else environment.transportFactory()
            check(environment.owned.compareAndSet(false, true)) {
                "The server environment belongs to another application."
            }
            val registry = buildContexts(environment)
            built = true
            if (transport != null) {
                thirdParty.forEach { it.attach(transport) }
            }
            return Application(
                environment = environment,
                registry = registry,
                thirdParty = thirdParty.toList(),
                index = index,
                log = log ?: DefaultLog,
                readSide = ReadSide(ReadSideFilters.of(readSideFilters), handlers)
            )
        }

        /**
         * Builds the contexts with the technologies of the given environment.
         *
         * If building a context fails, closes the contexts built before it, and releases
         * the environment, so that another application may own it.
         */
        @Suppress("TooGenericExceptionCaught") // Closes the built contexts, then rethrows.
        private fun buildContexts(environment: ServerEnvironment): ContextRegistry {
            val built = mutableListOf<BoundedContext>()
            try {
                contexts.forEach {
                    built.add(it.build(environment))
                }
            } catch (e: Throwable) {
                environment.owned.set(false)
                var failure = e
                try {
                    ContextRegistry(built).closeAll()
                } catch (closing: Throwable) {
                    failure = failure.withSuppressed(closing)
                }
                throw failure
            }
            return ContextRegistry(built)
        }

        /**
         * Throws if this builder has already built an application.
         */
        private fun checkNotBuilt() {
            check(!built) {
                "The application is already built. Please use another builder."
            }
        }
    }

    public companion object {

        /**
         * Creates a new builder of an application.
         */
        @JvmStatic
        public fun newBuilder(): Builder = Builder()
    }
}

/**
 * The read-side parts of an application.
 *
 * @property filters The read-side filters of the application.
 * @property appQueryHandlers The handlers of the Application Queries of the application.
 */
private class ReadSide(
    val filters: ReadSideFilters,
    val appQueryHandlers: AppQueryHandlers
)

/**
 * Throws if another application has the given third-party context.
 *
 * A third-party context publishes its events to the contexts of one application,
 * which closes it.
 */
private fun checkNotAttached(context: ThirdPartyContext) {
    check(!context.isAttached) {
        "The third-party context `${context.name.value}` already belongs" +
                " to another application."
    }
}
