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

import com.google.common.collect.ImmutableList
import com.google.errorprone.annotations.CanIgnoreReturnValue
import io.spine.annotation.Internal
import io.spine.annotation.VisibleForTesting
import io.spine.core.BoundedContextName
import io.spine.core.BoundedContextNames.assumingTestsValue
import io.spine.environment.Environment
import io.spine.environment.Tests
import io.spine.logging.WithLogging
import io.spine.server.async.AsyncExecution
import io.spine.server.bus.BusFilter
import io.spine.server.bus.Listener
import io.spine.server.bus.MessageDispatcher
import io.spine.server.command.AbstractAssignee
import io.spine.server.commandbus.CommandBus
import io.spine.server.commandbus.CommandDispatcher
import io.spine.server.commandbus.CommandDispatcherDelegate
import io.spine.server.delivery.Delivery
import io.spine.server.entity.Entity
import io.spine.server.entity.Repository
import io.spine.server.event.EventBus
import io.spine.server.event.EventDispatcher
import io.spine.server.stand.ReadSideFilter
import io.spine.server.stand.ReadSideFilters
import io.spine.server.stand.Stand
import io.spine.server.storage.StorageFactory
import io.spine.server.trace.TracerFactory
import io.spine.server.transport.TransportFactory
import io.spine.server.type.CommandEnvelope
import io.spine.server.type.EventEnvelope
import io.spine.system.server.NoOpSystemClient
import io.spine.system.server.SystemClient
import io.spine.system.server.SystemContext
import io.spine.system.server.SystemSettings
import io.spine.system.server.SystemWriteSide
import io.spine.type.TypeUrl
import io.spine.util.runKeepingFailure
import java.util.concurrent.atomic.AtomicLong
import java.util.function.Consumer
import kotlin.reflect.KClass

/**
 * A builder for producing `BoundedContext` instances.
 *
 * The contexts are built by the [Application] to which the builders are
 * [added][Application.Builder.add]. The application gives each context the technologies of
 * its [ServerEnvironment].
 *
 * A builder created for tests can also build its context by itself, without an [Application].
 */
@Suppress("TooManyFunctions") // The builder of the central type of the server.
public class BoundedContextBuilder private constructor(
    private val spec: ContextSpec,

    /**
     * Settings of the System context; may be changed later via [systemSettings].
     */
    private val systemSettings: SystemSettings,

    /**
     * Tells if this builder was created for a test-only context.
     *
     * Only such a builder can [build] a context by itself.
     */
    private val forTests: Boolean
) : WithLogging {

    private val commandBus: CommandBus.Builder = CommandBus.newBuilder()

    /**
     * Command dispatchers to be registered with the context [CommandBus]
     * after the Bounded Context creation.
     */
    private val commandDispatchers = mutableListOf<CommandDispatcher>()

    private val eventBus: EventBus.Builder = EventBus.newBuilder()

    /**
     * Event dispatchers to be registered with the context [EventBus] and/or
     * [IntegrationBroker][io.spine.server.integration.IntegrationBroker] after
     * the Bounded Context creation.
     */
    private val eventDispatchers = mutableListOf<EventDispatcher>()

    /**
     * The factory with which the repositories of the built context create their storages.
     *
     * If not set, the factory [configured][ServerEnvironment.storageFactory] in
     * the server environment of the application is used.
     *
     * Holds `null` if the factory was not [set][setStorageFactory] and the context
     * was not built yet.
     */
    internal var storageFactory: StorageFactory? = null
        private set

    /**
     * The delivery in which the repositories of the built context register their inboxes.
     *
     * If not set, the delivery [of][ServerEnvironment.delivery] the server
     * environment is used.
     *
     * Holds `null` if the delivery was not [set][setDelivery] and the context was not
     * built yet.
     */
    internal var delivery: Delivery? = null
        private set

    /**
     * The transport through which the built context exchanges messages with other contexts.
     *
     * If not set, the factory [configured][ServerEnvironment.transportFactory] in
     * the server environment of the application is used.
     *
     * Holds `null` if the factory was not [set][setTransportFactory] and the context
     * was not built yet.
     */
    internal var transportFactory: TransportFactory? = null
        private set

    /**
     * The factory of the tracers for the messages of the built context.
     *
     * If not set, the factory [configured][ServerEnvironment.tracing] in
     * the server environment of the application is used, if any.
     *
     * Holds `null` if the factory was not [set][setTracerFactory] and the context was not
     * built yet, or if the server environment of the application has no tracing configured.
     */
    internal var tracerFactory: TracerFactory? = null
        private set

    /**
     * The `Stand` of the context being built.
     *
     * Holds `null` until the context is being built.
     */
    private var stand: Stand? = null

    /** Repositories to be registered with the Bounded Context being built after its creation. */
    private val repositories = mutableListOf<Repository<*, *>>()

    /** The read-side filters of the context being built, in the order of adding. */
    private val readSideFilters = mutableListOf<ReadSideFilter<*>>()

    /**
     * The action to perform before the context is closed.
     *
     * Holds `null` if no action was [set][setOnBeforeClose].
     */
    internal var onBeforeClose: Consumer<BoundedContext>? = null
        private set

    /**
     * The execution of the asynchronous handlers of the built context.
     *
     * If not set, the builder creates the default one when the context is built.
     *
     * Holds `null` if none was [set][setAsyncExecution], and the context is not being
     * built yet.
     */
    internal var asyncExecution: AsyncExecution? = null
        private set

    /**
     * Creates a new builder with the given spec.
     *
     * @param spec The context spec for the built context.
     * @see BoundedContext.singleTenant
     * @see BoundedContext.multiTenant
     */
    internal constructor(spec: ContextSpec) :
            this(spec, SystemSettings.defaults(), forTests = false)

    /**
     * Obtains the context spec.
     */
    public fun spec(): ContextSpec = spec

    /**
     * Returns the name of the resulting context.
     */
    public fun name(): BoundedContextName = spec.name()

    /**
     * Tells whether this builder is creating a multi-tenant Bounded Context.
     */
    public val isMultiTenant: Boolean
        get() = spec.isMultiTenant

    /**
     * Obtains the instance of the `Stand` for the context to be built.
     *
     * This method must be invoked only from the [constructor][BoundedContext] of
     * the `BoundedContext`.
     */
    internal fun stand(): Stand =
        checkNotNull(stand) { "The `Stand` of `${name().value}` is not created yet." }

    /**
     * Convenience method for handling the cases of passing a repository, which is also
     * a message dispatcher to `addXxxDispatcher()` and `removeXxxDispatcher()` methods.
     *
     * Such a call can be made by a developer (presumably by mistake) because some repositories
     * *are* command- or event-dispatchers. Even though the methods [add] and [remove] are
     * the correct way of handling removing repositories, we do not want to play hard in this
     * case, and simply divert the flow to process the passed `Repository` via correct
     * counterpart methods.
     *
     * @param D The type of the dispatchers.
     * @param dispatcher The instance to handle.
     * @param repositoryConsumer The operation to perform if the passed instance is
     *   a `Repository`.
     * @param dispatcherConsumer The operation to perform if the passed instance is not
     *   a `Repository`.
     * @return This builder.
     */
    private fun <D : MessageDispatcher<*, *>> ifRepository(
        dispatcher: D,
        repositoryConsumer: (Repository<*, *>) -> Unit,
        dispatcherConsumer: (D) -> Unit
    ): BoundedContextBuilder = apply {
        if (dispatcher is Repository<*, *>) {
            repositoryConsumer(dispatcher)
        } else {
            dispatcherConsumer(dispatcher)
        }
    }

    /**
     * Adds the given assignee to the Bounded Context.
     *
     * @param assignee The assignee to add.
     */
    @CanIgnoreReturnValue
    public fun addAssignee(assignee: AbstractAssignee): BoundedContextBuilder =
        addCommandDispatcher(assignee)

    /**
     * Adds the passed command dispatcher to the dispatcher registration list that will be
     * processed after the Bounded Context is created.
     *
     * This method is also capable of registering user-defined [repositories][Repository]
     * that implement `CommandDispatcher`, but the [add] method should be preferred for this
     * purpose. The repositories provided by the framework do not implement `CommandDispatcher`:
     * those that dispatch commands do so via [CommandDispatcherDelegate].
     */
    @CanIgnoreReturnValue
    public fun addCommandDispatcher(commandDispatcher: CommandDispatcher): BoundedContextBuilder =
        ifRepository(
            commandDispatcher,
            repositoryConsumer = { add(it) },
            dispatcherConsumer = { commandDispatchers.add(it) }
        )

    /**
     * Adds a filter for commands.
     *
     * The order of appending the filters to the builder is the order of the filters in
     * the `CommandBus`.
     */
    @CanIgnoreReturnValue
    public fun addCommandFilter(filter: BusFilter<CommandEnvelope>): BoundedContextBuilder =
        apply { commandBus.appendFilter(filter) }

    /**
     * Adds a listener for commands posted to the `CommandBus` of the context being built.
     */
    @CanIgnoreReturnValue
    public fun addCommandListener(listener: Listener<CommandEnvelope>): BoundedContextBuilder =
        apply { commandBus.addListener(listener) }

    /**
     * Adds the passed event dispatcher to the dispatcher registration list that will be
     * processed after the Bounded Context is created.
     *
     * This method is also capable of registering [repositories][Repository] that implement
     * `EventDispatcher`, but the [add] method should be preferred for this purpose.
     */
    @CanIgnoreReturnValue
    public fun addEventDispatcher(eventDispatcher: EventDispatcher): BoundedContextBuilder =
        ifRepository(
            eventDispatcher,
            repositoryConsumer = { add(it) },
            dispatcherConsumer = { eventDispatchers.add(it) }
        )

    /**
     * Adds a filter for events.
     *
     * The order of appending the filters to the builder is the order of the filters in
     * the `EventBus`.
     *
     * @param filter The filter to add.
     */
    @CanIgnoreReturnValue
    public fun addEventFilter(filter: BusFilter<EventEnvelope>): BoundedContextBuilder =
        apply { eventBus.appendFilter(filter) }

    /**
     * Adds a filter for the messages that the context returns to readers.
     *
     * The filter handles the entity states that the context returns to the queries of
     * clients, and the entity states and events that it delivers to their subscriptions.
     * It also handles the entity states that a process manager of the context reads with
     * [select()][io.spine.server.procman.ProcessManager.select], on behalf of
     * the actor of the signal that the process manager handles.
     *
     * The filter also handles the entity states that
     * a [handler][io.spine.server.query.AppQueryHandler] of an Application Query
     * reads from the context, on behalf of the actor of that query.
     *
     * The filters of one message type run in the order of adding.
     *
     * @param filter The filter to add.
     */
    @CanIgnoreReturnValue
    public fun addReadSideFilter(filter: ReadSideFilter<*>): BoundedContextBuilder =
        apply { readSideFilters.add(filter) }

    /**
     * Adds a listener of the events posted to the `EventBus` of the context being built.
     */
    @CanIgnoreReturnValue
    public fun addEventListener(listener: Listener<EventEnvelope>): BoundedContextBuilder =
        apply { eventBus.addListener(listener) }

    /**
     * Adds the [default repository][DefaultRepository] for the passed entity class to
     * the repository registration list.
     */
    @CanIgnoreReturnValue
    public fun <I : Any, E : Entity<I, *>> add(entityClass: Class<E>): BoundedContextBuilder =
        add(DefaultRepository.of(entityClass))

    /**
     * Adds the specified entity class to this `BoundedContextBuilder`.
     *
     * A [default repository][DefaultRepository] instance will be created for this class.
     * This instance will be added to the repository registration list for
     * the bounded context being built.
     *
     * @param I The type of entity identifiers.
     * @param E The type of entities.
     */
    @CanIgnoreReturnValue
    public fun <I : Any, E : Entity<I, *>> add(entityClass: KClass<E>): BoundedContextBuilder =
        add(entityClass.java)

    /**
     * Adds the entity class given as the type argument to this `BoundedContextBuilder`.
     *
     * A [default repository][DefaultRepository] instance will be created for this class.
     * This instance will be added to the repository registration list for
     * the bounded context being built.
     *
     * ```kotlin
     * builder.add<ProjectAggregate>()
     * ```
     *
     * @param E The type of entities.
     */
    @CanIgnoreReturnValue
    @JvmSynthetic // A reified function works only when inlined, so Java cannot call it.
    public inline fun <reified E : Entity<*, *>> add(): BoundedContextBuilder {
        // The type of the identifiers cannot be named here. It is not needed either,
        // since the default repository reads it from the entity class.
        @Suppress("UNCHECKED_CAST")
        val entityClass = E::class.java as Class<Entity<Any, *>>
        return add(entityClass)
    }

    /**
     * Adds the passed repository to the registration list, which will be processed after
     * the Bounded Context is created.
     */
    @CanIgnoreReturnValue
    public fun add(repository: Repository<*, *>): BoundedContextBuilder =
        apply { repositories.add(repository) }

    /**
     * Removes the passed command dispatcher from the corresponding registration list.
     */
    @CanIgnoreReturnValue
    public fun removeCommandDispatcher(
        commandDispatcher: CommandDispatcher
    ): BoundedContextBuilder =
        ifRepository(
            commandDispatcher,
            repositoryConsumer = { remove(it) },
            dispatcherConsumer = { commandDispatchers.remove(it) }
        )

    /**
     * Removes the passed event dispatcher from the corresponding registration list.
     */
    @CanIgnoreReturnValue
    public fun removeEventDispatcher(eventDispatcher: EventDispatcher): BoundedContextBuilder =
        ifRepository(
            eventDispatcher,
            repositoryConsumer = { remove(it) },
            dispatcherConsumer = { eventDispatchers.remove(it) }
        )

    /**
     * Removes the repository from the registration list by the passed entity class.
     */
    @CanIgnoreReturnValue
    public fun <I : Any, E : Entity<I, *>> remove(entityClass: Class<E>): BoundedContextBuilder =
        apply { repositories.removeIf { it.entityClass() == entityClass } }

    /**
     * Removes the passed repository from the registration list.
     */
    @CanIgnoreReturnValue
    public fun remove(repository: Repository<*, *>): BoundedContextBuilder =
        apply { repositories.remove(repository) }

    /**
     * Verifies if the passed command dispatcher was previously added into the registration list
     * of the Bounded Context this builder is going to build.
     */
    @VisibleForTesting
    internal fun hasCommandDispatcher(commandDispatcher: CommandDispatcher): Boolean =
        if (commandDispatcher is Repository<*, *>) {
            hasRepository(commandDispatcher)
        } else {
            commandDispatchers.contains(commandDispatcher)
        }

    /**
     * Verifies if the passed event dispatcher was previously added into the registration list
     * of the Bounded Context this builder is going to build.
     */
    @VisibleForTesting
    internal fun hasEventDispatcher(eventDispatcher: EventDispatcher): Boolean =
        if (eventDispatcher is Repository<*, *>) {
            hasRepository(eventDispatcher)
        } else {
            eventDispatchers.contains(eventDispatcher)
        }

    /**
     * Verifies if the repository with a passed entity class was previously added into the
     * registration list of the Bounded Context this builder is going to build.
     */
    @VisibleForTesting
    internal fun <I : Any, E : Entity<I, *>> hasRepository(entityClass: Class<E>): Boolean =
        repositories.any { it.entityClass() == entityClass }

    /**
     * Verifies if the passed repository was previously added into the registration list
     * of the Bounded Context this builder is going to build.
     */
    @VisibleForTesting
    internal fun hasRepository(repository: Repository<*, *>): Boolean =
        repositories.contains(repository)

    /**
     * Obtains the list of repositories added to the builder by the time of the call.
     *
     * Adding repositories to the builder after this method returns will not update the
     * returned list.
     */
    public fun repositories(): ImmutableList<Repository<*, *>> =
        ImmutableList.copyOf(repositories)

    /**
     * Obtains the types of the commands that the context built by this builder is going
     * to handle.
     *
     * The commands are those of the command dispatchers added to the builder by the time
     * of the call, and of the repositories and the event dispatchers that delegate the
     * dispatching of commands to them.
     */
    internal fun commandTypes(): Set<TypeUrl> {
        val ofDelegates = (repositories + eventDispatchers)
            .filterIsInstance<CommandDispatcherDelegate>()
            .flatMap { it.commandClasses() }
        val ofDispatchers = commandDispatchers.flatMap { it.messageClasses() }
        return (ofDelegates + ofDispatchers)
            .map { it.typeUrl() }
            .toSet()
    }

    /**
     * Obtains the configuration of the System context.
     *
     * With it, users are able to change the behavior of the system context.
     *
     * @see SystemSettings
     */
    public fun systemSettings(): SystemSettings = systemSettings

    /**
     * Sets the factory with which the repositories of the built context create their storages.
     *
     * If not set, the factory [configured][ServerEnvironment.storageFactory] in
     * the server environment of the application is used.
     *
     * The System context of the built context uses the same factory.
     *
     * @param factory The factory of the storages.
     */
    @CanIgnoreReturnValue
    internal fun setStorageFactory(factory: StorageFactory): BoundedContextBuilder =
        apply { storageFactory = factory }

    /**
     * Sets the delivery in which the repositories of the built context register their inboxes.
     *
     * If not set, the delivery [of][ServerEnvironment.delivery] the server
     * environment is used.
     *
     * The System context of the built context uses the same delivery.
     *
     * @param delivery The delivery of the messages to the entities of the context.
     */
    @CanIgnoreReturnValue
    internal fun setDelivery(delivery: Delivery): BoundedContextBuilder =
        apply { this.delivery = delivery }

    /**
     * Sets the transport through which the built context exchanges messages with
     * other contexts.
     *
     * If not set, the factory [configured][ServerEnvironment.transportFactory] in
     * the server environment of the application is used.
     *
     * The System context of the built context uses the same factory.
     *
     * @param factory The factory of the transport.
     */
    @CanIgnoreReturnValue
    internal fun setTransportFactory(factory: TransportFactory): BoundedContextBuilder =
        apply { transportFactory = factory }

    /**
     * Sets the factory of the tracers for the messages of the built context.
     *
     * If not set, the factory [configured][ServerEnvironment.tracing] in
     * the server environment of the application is used, if any.
     *
     * The System context of the built context, which traces the messages, uses
     * this factory.
     *
     * @param factory The factory of the tracers.
     */
    @CanIgnoreReturnValue
    internal fun setTracerFactory(factory: TracerFactory): BoundedContextBuilder =
        apply { tracerFactory = factory }

    /**
     * Builds a test-only Bounded Context.
     *
     * Only a builder created by one of the `assumingTests()` methods, such as
     * [assumingTests], can build its context by itself. The context is the only
     * context of a new [Application]. The application has a new [ServerEnvironment]
     * with the technologies of the current environment type: in tests, the in-memory storage
     * and transport, and a local `Delivery`. The technologies set on this builder are
     * used instead of those of the environment.
     *
     * Closing the context closes the application as well, once the context and its System
     * context are closed. The application then closes its tenant index, if it created one, and
     * the environment. If the application fails to build, the environment is closed at once.
     *
     * To build several contexts that work together, or to give a context the technologies
     * of a particular environment, add the builders to an `Application` instead.
     *
     * @return A new `BoundedContext`.
     * @throws IllegalStateException If this builder was not created for tests.
     */
    @Internal
    @VisibleForTesting
    @Suppress("TooGenericExceptionCaught") // Closes the environment, and rethrows what was caught.
    public fun build(): BoundedContext {
        check(forTests) {
            "The context `${name().value}` cannot be built by itself, because its builder was" +
                    " not created for tests. Add the builder to an `Application` instead."
        }
        val environment = ServerEnvironment.newBuilder().build()
        val application = try {
            Application.newBuilder()
                .setServerEnvironment(environment)
                .add(this)
                .build()
        } catch (t: Throwable) {
            closeAfterFailure(environment, t)
            throw t
        }
        // An application builds only domain contexts.
        val context = application.contexts()[0] as DomainContext
        context.runAfterClose { application.close() }
        return context
    }

    /**
     * Creates a new instance of `BoundedContext` with the set configurations.
     *
     * The [Application] calls this method when it is built. The technologies not set
     * on this builder are taken from the [ServerEnvironment] of the application.
     *
     * The resulting domain-specific Bounded Context has an internal System Bounded Context.
     * The entities of the System domain describe the entities of the resulting Bounded Context.
     *
     * The System Bounded Context shares some configuration with the Domain Bounded Context,
     * such as:
     *  - tenancy;
     *  - the [storage factory][setStorageFactory];
     *  - the [delivery][setDelivery];
     *  - the [transport factory][setTransportFactory];
     *  - the [tracer factory][setTracerFactory].
     *
     * All the other configuration is NOT shared.
     *
     * The name of the System Bounded Context is derived from the name of the Domain Bounded
     * Context.
     *
     * If the domain context cannot be created, the method closes the System context
     * before throwing. If registering the repositories or the dispatchers fails, the method
     * closes the context before throwing. Registering fails, among other reasons, with
     * [InsufficientVisibilityError][io.spine.server.event.model.InsufficientVisibilityError]
     * if a receptor of the context subscribes to an internal entity state that
     * the context does not serve.
     *
     * @param environment The environment of the application of the context.
     * @return A new `BoundedContext`.
     */
    @Suppress("TooGenericExceptionCaught") // Closes what was created, and rethrows what was caught.
    internal fun build(environment: ServerEnvironment): BoundedContext {
        useTechnologiesOf(environment)
        if (asyncExecution == null) {
            asyncExecution = defaultAsyncExecution()
        }
        val system = buildSystem()
        val result = try {
            buildDomain(system)
        } catch (t: Throwable) {
            // The domain context, which would close its System context, does not exist.
            closeAfterFailure(system, t)
            throw t
        }
        try {
            logger.atDebug().log { "${result.nameForLogging()} created." }
            registerRepositories(result)
            result.checkStatesSubscribedByRepositories()
            registerDispatchers(result)
        } catch (t: Throwable) {
            closeAfterFailure(result, t)
            throw t
        }
        return result
    }

    /**
     * Builds the `EventBus` of the given context, which this builder builds.
     *
     * The `EventBus` passes the posted events to the `Stand` of the context.
     */
    internal fun buildEventBus(context: BoundedContext): EventBus {
        eventBus.injectContext(context)
        eventBus.addListener(stand().eventListener())
        return eventBus.build()
    }

    /**
     * Sets the action to be performed before the context is closed.
     *
     * The action is performed when [BoundedContext.close] is called for the open
     * context, before any of its parts is closed. The action gets the context.
     *
     * @param consumer The action to perform.
     */
    public fun setOnBeforeClose(consumer: Consumer<BoundedContext>): BoundedContextBuilder =
        apply { onBeforeClose = consumer }

    /**
     * Sets the execution that runs the work of the asynchronous handlers of the context,
     * such as [AsyncAssignee][io.spine.server.command.AsyncAssignee].
     *
     * In Kotlin, the `asyncExecution` function builds the execution:
     * ```kotlin
     * val shipping = singleTenantContext("Shipping") {
     *     setAsyncExecution(asyncExecution {
     *         limit<AcmeRpcHandler>(2)
     *     })
     *     addAssignee(AcmeRpcHandler(acme))
     * }
     * ```
     *
     * In Java:
     * ```java
     * var shipping = BoundedContext.singleTenant("Shipping")
     *         .setAsyncExecution(AsyncExecution.newBuilder()
     *                 .setLimit(AcmeRpcHandler.class, 2)
     *                 .build())
     *         .addAssignee(new AcmeRpcHandler(acme));
     * ```
     *
     * If no execution is set, the builder gives the context a default one, which depends
     * on the environment in which the context is built:
     *  - Under the [Tests] environment, it is [AsyncExecution.onCallingThread].
     *    A handler works on the thread that posts the signal, so a test sees the results of
     *    the handler as soon as the posting returns.
     *  - In any other environment, it is the execution that [AsyncExecution.newBuilder]
     *    builds with its default settings:
     *     - At most 8 invocations of a handler class are ongoing at once.
     *       See [setLimit(Int)][AsyncExecution.Builder.setLimit].
     *     - When the context is closed, the execution waits for its invocations
     *       for 30 seconds at most.
     *       See [setCloseTimeout(Duration)][AsyncExecution.Builder.setCloseTimeout].
     *     - The invocations run on daemon threads named after the context.
     *       The threads are created when the first invocation arrives, so a context
     *       without asynchronous handlers has none.
     *
     * The context closes the execution when the context is closed, so each context needs
     * an execution of its own.
     *
     * @param execution The execution to use.
     */
    @CanIgnoreReturnValue
    public fun setAsyncExecution(execution: AsyncExecution): BoundedContextBuilder =
        apply { asyncExecution = execution }

    /**
     * Builds the `CommandBus` of the context, which this builder builds.
     */
    internal fun buildCommandBus(): CommandBus = commandBus.build()

    private fun registerRepositories(context: BoundedContext) {
        repositories.forEach { repository ->
            context.register(repository)
            logger.atDebug().log { "`$repository` registered." }
        }
    }

    private fun registerDispatchers(context: BoundedContext) {
        commandDispatchers.forEach { context.registerCommandDispatcher(it) }
        eventDispatchers.forEach { context.registerEventDispatcher(it) }
    }

    private fun buildDomain(system: SystemContext): BoundedContext {
        val systemClient = system.createClient()
        val result = doBuild(systemClient, system.stand()) {
            DomainContext.newInstance(it, systemClient)
        }
        system.attachDomain(result)
        return result
    }

    private fun buildSystem(): SystemContext {
        val system = BoundedContextBuilder(systemSpec(), systemSettings, forTests = false)
        shareTechnologiesWith(system)
        // A System context has no asynchronous handlers, so it needs no threads for them.
        system.asyncExecution = AsyncExecution.onCallingThread()
        return system.doBuild(NoOpSystemClient.INSTANCE) { SystemContext.newInstance(it) }
    }

    /**
     * Passes the technologies set on this builder to the builder of the System context.
     */
    private fun shareTechnologiesWith(system: BoundedContextBuilder) {
        system.storageFactory = storageFactory
        system.delivery = delivery
        system.transportFactory = transportFactory
        system.tracerFactory = tracerFactory
    }

    /**
     * Takes the technologies not set on this builder from the given environment.
     */
    private fun useTechnologiesOf(environment: ServerEnvironment) {
        if (storageFactory == null) {
            storageFactory = environment.storageFactory()
        }
        if (delivery == null) {
            delivery = environment.delivery()
        }
        if (transportFactory == null) {
            transportFactory = environment.transportFactory()
        }
        if (tracerFactory == null) {
            tracerFactory = environment.tracing().orElse(null)
        }
    }

    private fun systemSpec(): ContextSpec {
        val systemSpec = spec.toSystem()
        return if (systemSettings.includePersistentEvents()) {
            systemSpec
        } else {
            systemSpec.notStoringEvents()
        }
    }

    /**
     * Creates the context with the given factory.
     *
     * Creates the `Stand` of the context before calling the factory, since the constructor
     * of the `BoundedContext` takes it from this builder.
     *
     * @param B The type of the created context.
     * @param client The client of the System context of the created context.
     * @param systemStand The `Stand` of the System context, whose subscriptions
     *   the `Stand` of the created domain context shares, or `null` if the created context
     *   is a System one.
     * @param instanceFactory Creates the context from this builder.
     */
    private fun <B : BoundedContext> doBuild(
        client: SystemClient,
        systemStand: Stand? = null,
        instanceFactory: (BoundedContextBuilder) -> B
    ): B {
        initCommandBus(client.writeSide())
        stand = createStand(systemStand)
        return instanceFactory(this)
    }

    private fun initCommandBus(systemWriteSide: SystemWriteSide) {
        commandBus.setMultiTenant(isMultiTenant)
        commandBus.injectSystem(systemWriteSide)
    }

    private fun createStand(systemStand: Stand?): Stand {
        val filters = ReadSideFilters.of(readSideFilters).producedBy(name())
        val builder = Stand.newBuilder()
            .setMultiTenant(isMultiTenant)
            .setReadSideFilters(filters)
        if (systemStand != null) {
            builder.withSubscriptionRegistryFrom(systemStand)
        }
        return builder.build()
    }

    public companion object {

        /**
         * Counts the builders of test-only Bounded Contexts created in this JVM without a name.
         *
         * Gives each of these contexts a name of its own, because two contexts of one
         * application cannot have one name.
         */
        private val testContextCounter = AtomicLong()

        /**
         * Creates a new builder for a test-only Bounded Context.
         *
         * The name of the context is `AssumingTests` followed by a number, such as
         * `AssumingTests-1`. Each call gives a new number, so that several such contexts
         * can be open at once.
         *
         * The builder can [build] the context by itself.
         *
         * @param multiTenant Tells if the context is multi-tenant.
         */
        @Internal
        @VisibleForTesting
        @JvmStatic
        public fun assumingTests(multiTenant: Boolean): BoundedContextBuilder {
            val name = "${assumingTestsValue()}-${testContextCounter.incrementAndGet()}"
            return assumingTests(name, multiTenant)
        }

        /**
         * Creates a new builder for a single-tenant test-only Bounded Context.
         *
         * The name of the context is `AssumingTests` followed by a number, such as
         * `AssumingTests-1`.
         *
         * The builder can [build] the context by itself.
         */
        @Internal
        @VisibleForTesting
        @JvmStatic
        public fun assumingTests(): BoundedContextBuilder = assumingTests(multiTenant = false)

        /**
         * Creates a new builder for a single-tenant test-only Bounded Context with
         * the given name.
         *
         * The builder can [build] the context by itself.
         *
         * @param name The name of the context.
         */
        @Internal
        @VisibleForTesting
        @JvmStatic
        public fun assumingTests(name: String): BoundedContextBuilder =
            assumingTests(name, multiTenant = false)

        /**
         * Creates a new builder for a test-only Bounded Context with the given name.
         *
         * The builder can [build] the context by itself.
         *
         * @param name The name of the context.
         * @param multiTenant Tells if the context is multi-tenant.
         */
        @Internal
        @VisibleForTesting
        @JvmStatic
        public fun assumingTests(name: String, multiTenant: Boolean): BoundedContextBuilder {
            val spec = if (multiTenant) {
                ContextSpec.multiTenant(name)
            } else {
                ContextSpec.singleTenant(name)
            }
            return BoundedContextBuilder(spec, SystemSettings.defaults(), forTests = true)
        }

        /**
         * Closes what was created for a build that failed.
         *
         * The caller never gets it, so nobody else can close it. Left open, a context would
         * keep its repositories, and their inboxes in the `Delivery`; an environment,
         * its storage and its transport.
         *
         * @param resource The context or the environment to close.
         * @param failure The error that failed the build; whatever closing throws, even
         *   an `Error`, is added to it as suppressed, so it does not replace the failure,
         *   unless closing throws the failure itself.
         */
        private fun closeAfterFailure(resource: Closeable, failure: Throwable) {
            // The given failure comes back as is, with the failure of closing added to it.
            runKeepingFailure(failure) { resource.close() }
        }

        /**
         * Creates the execution for a context whose builder has none.
         *
         * The execution runs a handler on the calling thread under the [Tests] environment,
         * and on its own threads otherwise.
         *
         * See [setAsyncExecution] for the settings of the created execution.
         */
        private fun defaultAsyncExecution(): AsyncExecution =
            if (Environment.instance().`is`(Tests::class.java)) {
                AsyncExecution.onCallingThread()
            } else {
                AsyncExecution.newBuilder().build()
            }
    }
}
