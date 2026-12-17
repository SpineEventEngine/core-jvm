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

import io.spine.annotation.Internal
import io.spine.base.EntityState
import io.spine.core.BoundedContextName
import io.spine.logging.WithLogging
import io.spine.server.async.AsyncExecution
import io.spine.server.bus.Listener
import io.spine.server.commandbus.CommandBus
import io.spine.server.commandbus.CommandDispatcher
import io.spine.server.commandbus.CommandDispatcherDelegate
import io.spine.server.commandbus.DelegatingCommandDispatcher
import io.spine.server.delivery.Delivery
import io.spine.server.entity.Entity
import io.spine.server.entity.Repository
import io.spine.server.entity.model.EntityClass.asEntityClass
import io.spine.server.event.DelegatingEventDispatcher
import io.spine.server.event.EventBus
import io.spine.server.event.EventDispatcher
import io.spine.server.event.EventDispatcherDelegate
import io.spine.server.event.StateUpdateDispatcher
import io.spine.server.event.model.InsufficientVisibilityError
import io.spine.server.integration.IntegrationBroker
import io.spine.server.security.Security.allowOnlyFrameworkServer
import io.spine.server.stand.Stand
import io.spine.server.storage.StorageFactory
import io.spine.server.transport.TransportFactory
import io.spine.server.type.CommandEnvelope
import io.spine.server.type.EventEnvelope
import io.spine.system.server.SystemClient
import io.spine.system.server.SystemContext
import io.spine.type.TypeName
import io.spine.type.isInternal
import io.spine.type.sourceName
import io.spine.util.runKeepingFailure
import io.spine.util.throwIfAny
import java.util.Optional
import java.util.function.Consumer

/**
 * A logical and structural boundary of a model.
 *
 * Logically, a Bounded Context represents a subsystem built to be described with the same
 * Ubiquitous Language. Any term within a single bounded context has a single meaning and may or
 * may not map to another term in the language of another Bounded Context.
 *
 * The Ubiquitous Language of a Bounded Context is represented by such concepts as the entity
 * state, event, and command types, entity types, and others. An entity and its adjacent types
 * belong to the Bounded Context that the entity [Repository] is registered in.
 *
 * Structurally, a Bounded Context brings together all the infrastructure required for
 * the components of a model to cooperate.
 *
 * An instance of `BoundedContext` acts as a major point of configuration for all
 * the model elements that belong to it.
 *
 * Bounded Contexts are built by an [Application], which gives them the technologies of
 * its [ServerEnvironment]. Within an application, a Bounded Context has a name of its own
 * and serves entity state types of its own. [Building][Application.Builder.build]
 * the application fails with [DuplicateContextNameException] if two of its contexts have
 * the same name, and with [DuplicateEntityStateException] if two of its contexts serve
 * one entity state type.
 *
 * See [Martin Fowler on Bounded Contexts](https://martinfowler.com/bliki/BoundedContext.html).
 */
@Suppress("TooManyFunctions") // The central type of the server.
public abstract class BoundedContext : Comparable<BoundedContext>, Closeable, WithLogging {

    /** Basic features of the context. */
    private val spec: ContextSpec

    /** The factory with which the repositories of the context create their storages. */
    private val storageFactory: StorageFactory

    /** The delivery in which the repositories of the context register their inboxes. */
    private val delivery: Delivery

    /** The transport through which the context exchanges messages with other contexts. */
    private val transportFactory: TransportFactory

    /** The Command Bus of this context. */
    private val commandBus: CommandBus

    /** The Event Bus of this context. */
    private val eventBus: EventBus

    /** The broker for interaction with other contexts. */
    private val broker: IntegrationBroker

    /** The bridge to the read-side of the context. */
    private val stand: Stand

    /** Controls access to entities of all registered repositories. */
    private val guard: VisibilityGuard

    /** Provides access to internally used features of the context. */
    private val internalAccess: InternalAccess

    /**
     * The action to perform when [close] is called for this context while it is
     * open, before any of its parts is closed.
     *
     * The action gets this context. If the action throws, the parts of the context are
     * still closed, and then the exception goes to the caller of `close()`.
     *
     * The property is `null` if no action was
     * [set][BoundedContextBuilder.setOnBeforeClose] in the builder of the context.
     */
    private val onBeforeClose: Consumer<BoundedContext>?

    /** The execution of the asynchronous handlers of this context. */
    private val asyncExecution: AsyncExecution

    /** The currently installed probe. */
    private var probe: Probe? = null

    /**
     * Creates a new instance.
     *
     * This constructor is for internal use of the framework. Application developers should not
     * create classes derived from `BoundedContext`.
     *
     * @param builder The builder of the context.
     * @throws IllegalStateException If called from a derived class, which is not a part of
     *   the framework, or if the builder lacks a technology the context needs.
     */
    @Internal
    @Suppress("LeakingThis") // To inject dependencies.
    protected constructor(builder: BoundedContextBuilder) {
        checkInheritance()
        guard = VisibilityGuard.newInstance()
        spec = builder.spec()
        storageFactory = checkNotNull(builder.storageFactory) {
            "The storage factory of `${spec.name().value}` is not set."
        }
        delivery = checkNotNull(builder.delivery) {
            "The delivery of `${spec.name().value}` is not set."
        }
        transportFactory = checkNotNull(builder.transportFactory) {
            "The transport factory of `${spec.name().value}` is not set."
        }
        eventBus = builder.buildEventBus(this)
        stand = builder.stand()
        broker = IntegrationBroker()
        commandBus = builder.buildCommandBus()
        internalAccess = InternalAccess()
        onBeforeClose = builder.onBeforeClose
        asyncExecution = checkNotNull(builder.asyncExecution) {
            "The asynchronous execution of `${spec.name().value}` is not set."
        }
    }

    /**
     * Performs post-creation initialization of the instance.
     *
     * This method must be called shortly after the constructor so that the instance can
     * perform dependency injections steps that cannot be performed in the constructor.
     */
    protected fun init() {
        introduceTo(asyncExecution)
        eventBus.registerWith(this)
        broker.registerWith(this)
    }

    /**
     * Registers the given execution with this context, if the execution wants to know
     * the context it serves.
     *
     * This method always passes this context to such an execution, even if the execution
     * is already registered, so that an execution that serves another context can refuse.
     */
    private fun introduceTo(execution: AsyncExecution) {
        if (execution is ContextAware) {
            execution.registerWith(this)
        }
    }

    /**
     * Prevents 3rd party code from creating classes extending from `BoundedContext`.
     */
    private fun checkInheritance() {
        val thisClass = javaClass
        check(thisClass == DomainContext::class.java || thisClass == SystemContext::class.java) {
            "The class `BoundedContext` is not designed for inheritance by the framework users."
        }
    }

    /**
     * Adds the passed repository to the context.
     *
     * The [builder][BoundedContextBuilder] calls this method for each repository
     * added to it, before the context is returned. So an [Application] knows all
     * the repositories of its contexts when it is built. A System context calls this method
     * for its own repositories while it is built.
     *
     * A repository that dispatches events is registered with the buses of this context once
     * the context accepts it.
     *
     * @throws IllegalStateException If this context is closed, or already has a repository
     *   of the entity state type of the passed one.
     */
    internal fun register(repository: Repository<*, *>) {
        checkOpen()
        registerIfAware(repository)
        guard.register(repository)
        // The guard holds the repository now, so this context serves its entities
        // even if registering with the buses or the callback fails.
        if (repository is EventDispatcher) {
            registerWithBuses(repository)
        }
        repository.onRegistered()
    }

    /**
     * Creates and registers the [default repository][DefaultRepository] for the passed
     * class of entities.
     *
     * @param entityClass The class of entities which will be served by a [DefaultRepository].
     * @see register
     */
    internal fun <I : Any, E : Entity<I, *>> register(entityClass: Class<E>) {
        register(DefaultRepository.of(entityClass))
    }

    /**
     * Registers the passed command dispatcher with the `CommandBus`.
     *
     * @throws IllegalArgumentException If the passed dispatcher is a repository, which only
     *   [register] adds to a context.
     */
    internal fun registerCommandDispatcher(dispatcher: CommandDispatcher) {
        checkNotRepository(dispatcher)
        registerIfAware(dispatcher)
        if (dispatcher.dispatchesCommands()) {
            commandBus.register(dispatcher)
        }
        if (dispatcher is EventDispatcherDelegate) {
            registerEventDispatcher(dispatcher)
        }
    }

    /**
     * Registers the passed command dispatcher delegate with the `CommandBus`.
     *
     * @see registerCommandDispatcher
     */
    private fun registerCommandDispatcher(dispatcher: CommandDispatcherDelegate) {
        if (dispatcher.dispatchesCommands()) {
            registerCommandDispatcher(DelegatingCommandDispatcher.of(dispatcher))
        }
    }

    private fun unregisterCommandDispatcher(dispatcher: CommandDispatcherDelegate) {
        if (dispatcher.dispatchesCommands()) {
            commandBus.unregister(dispatcher)
        }
    }

    /**
     * Registers the passed event dispatcher with this context.
     *
     * Registers the dispatcher with the buses of this context. If the dispatcher is
     * [ContextAware], it is first registered with this context.
     *
     * @throws IllegalArgumentException If the passed dispatcher is a repository, which only
     *   [register] adds to a context.
     * @see unregisterEventDispatcher
     */
    internal fun registerEventDispatcher(dispatcher: EventDispatcher) {
        allowOnlyFrameworkServer()
        checkNotRepository(dispatcher)
        checkSubscribedStates(dispatcher)
        registerIfAware(dispatcher)
        registerWithBuses(dispatcher)
    }

    /**
     * Ensures that the repositories of this context subscribe to no internal entity
     * state that this context does not serve.
     *
     * Call this method after all the repositories are registered, so that their order
     * does not matter.
     *
     * @throws InsufficientVisibilityError If a repository subscribes to such a state.
     */
    internal fun checkStatesSubscribedByRepositories() {
        guard.repositories().forEach { checkSubscribedStates(it) }
    }

    /**
     * Ensures that the passed receptor subscribes to no internal entity state that
     * this context does not serve.
     *
     * @throws InsufficientVisibilityError If the receptor subscribes to such a state.
     */
    private fun checkSubscribedStates(receptor: Any) {
        if (receptor !is StateUpdateDispatcher) {
            return
        }
        for (state in receptor.stateClasses()) {
            val stateClass = state.value()
            if (!guard.hasRepository(stateClass) && stateClass.isInternal()) {
                throw InsufficientVisibilityError(TypeName.of(stateClass), receptor, name())
            }
        }
    }

    /**
     * Registers the passed event dispatcher with the buses of this context.
     *
     * If the given instance dispatches events, registers it with the `EventBus`
     * and with the read side of the System context. If it takes the events of other contexts,
     * registers it with the `IntegrationBroker`, which asks other contexts for its events
     * and entity state updates. If it is a [CommandDispatcherDelegate] as well, registers
     * it with the `CommandBus`.
     */
    private fun registerWithBuses(dispatcher: EventDispatcher) {
        if (dispatcher.dispatchesEvents()) {
            eventBus.register(dispatcher)
            val systemReadSide = systemClient().readSide()
            systemReadSide.register(dispatcher)
        }
        if (asksBrokerFor(dispatcher)) {
            broker.register(dispatcher)
        }
        if (dispatcher is CommandDispatcherDelegate) {
            registerCommandDispatcher(dispatcher)
        }
    }

    /**
     * Unregisters the passed event dispatcher from the buses of this context.
     *
     * If the given instance dispatches events, unregisters it from the `EventBus`.
     * If it takes the events of other contexts, unregisters it from
     * the `IntegrationBroker`.
     *
     * @see registerEventDispatcher
     */
    private fun unregisterEventDispatcher(dispatcher: EventDispatcher) {
        allowOnlyFrameworkServer()
        unregisterIfAware(dispatcher)
        if (dispatcher.dispatchesEvents()) {
            eventBus.unregister(dispatcher)
            val systemReadSide = systemClient().readSide()
            systemReadSide.unregister(dispatcher)
        }
        if (asksBrokerFor(dispatcher)) {
            broker.unregister(dispatcher)
        }
        if (dispatcher is CommandDispatcherDelegate) {
            unregisterCommandDispatcher(dispatcher)
        }
    }

    /**
     * Tells if this context asks the integration broker for the events and the entity state
     * updates of the passed dispatcher.
     *
     * A System context never asks the broker for events or state updates. The System
     * contexts of other domain contexts post the events of the same types, and
     * the repositories of a System context must see only the events of its own domain context.
     */
    private fun asksBrokerFor(dispatcher: EventDispatcher): Boolean =
        dispatcher.dispatchesEvents()
                && dispatcher.takesEventsOfOtherContexts()
                && this !is SystemContext

    /**
     * Registers the passed delegate of an [EventDispatcher] with the buses of this context.
     *
     * @see registerEventDispatcher
     */
    private fun registerEventDispatcher(dispatcher: EventDispatcherDelegate) {
        val delegate = DelegatingEventDispatcher.of(dispatcher)
        registerEventDispatcher(delegate)
    }

    /**
     * If the given `contextPart` is [ContextAware],
     * [registers][ContextAware.registerWith] it with this context.
     */
    private fun registerIfAware(contextPart: Any) {
        if (contextPart is ContextAware && !contextPart.isRegistered) {
            contextPart.registerWith(this)
        }
    }

    /**
     * Obtains the set of all entity type names, the states internal to this context included.
     */
    public fun stateTypes(): Set<TypeName> = guard.allEntityTypes()

    /**
     * Verifies if this Bounded Context contains entities of the passed class.
     *
     * This method counts the entities whose states are internal too.
     */
    public fun hasEntitiesOfType(entityClass: Class<out Entity<*, *>>): Boolean {
        val cls = asEntityClass(entityClass)
        return guard.hasRepository(cls.stateClass())
    }

    /**
     * Tells if this Bounded Context has entities of the given type.
     *
     * This method counts the entities whose states are internal too.
     */
    @JvmSynthetic // A reified function works only when inlined, so Java cannot call it.
    public inline fun <reified E : Entity<*, *>> hasEntitiesOfType(): Boolean =
        hasEntitiesOfType(E::class.java)

    /**
     * Verifies if this Bounded Context has entities with the state of the passed class.
     *
     * This method counts the entities whose states are internal too.
     */
    public fun hasEntitiesWithState(stateClass: Class<out EntityState<*>>): Boolean =
        guard.hasRepository(stateClass)

    /**
     * Tells if this Bounded Context has entities with the given state type.
     *
     * This method counts the entities whose states are internal too.
     */
    @JvmSynthetic // A reified function works only when inlined, so Java cannot call it.
    public inline fun <reified S : EntityState<*>> hasEntitiesWithState(): Boolean =
        hasEntitiesWithState(S::class.java)

    /**
     * Obtains the repositories of this Bounded Context, the repositories of the entities
     * with internal states included.
     *
     * The set is empty after the context is closed.
     */
    internal fun repositories(): Set<Repository<*, *>> = guard.repositories()

    /**
     * Obtains the types of the commands that this Bounded Context handles.
     */
    internal fun commandTypes(): Set<TypeName> =
        commandBus.registeredCommandClasses()
            .map { it.typeName() }
            .toSet()

    /** Obtains instance of [CommandBus] of this `BoundedContext`. */
    public fun commandBus(): CommandBus = commandBus

    /** Obtains instance of [EventBus] of this `BoundedContext`. */
    public fun eventBus(): EventBus = eventBus

    /** Obtains instance of [Stand] of this `BoundedContext`. */
    public fun stand(): Stand = stand

    /**
     * Obtains an ID of the Bounded Context.
     *
     * The ID allows identifying a Bounded Context in a multi-context application.
     * Two Bounded Contexts of an application cannot have the same ID.
     *
     * @return The ID of this `BoundedContext`.
     */
    public fun name(): BoundedContextName = spec.name()

    /**
     * Obtains specification of this context.
     */
    public fun spec(): ContextSpec = spec

    /**
     * Is `true` if the Bounded Context is designed to serve more than one tenant of
     * the application, `false` otherwise.
     */
    public val isMultiTenant: Boolean
        get() = spec.isMultiTenant

    /**
     * Obtains instance of [SystemClient] of this `BoundedContext`.
     */
    @Internal
    public abstract fun systemClient(): SystemClient

    /**
     * Returns `this` if it is a domain context, or the domain context
     * associated with a system context.
     */
    @Internal
    protected abstract fun domainContext(): BoundedContext

    /**
     * Closes the `BoundedContext` performing all necessary clean-ups.
     *
     * This method performs the following:
     *  1. If the context is open, invokes the action
     *     [set][BoundedContextBuilder.setOnBeforeClose] to run before closing, if it was
     *     configured when the context was [built][BoundedContextBuilder].
     *  2. Closes the [execution][BoundedContextBuilder.setAsyncExecution] of
     *     asynchronous handlers. The execution waits for the handlers that are still running.
     *  3. Closes [CommandBus].
     *  4. Closes [EventBus].
     *  5. Closes [IntegrationBroker].
     *  6. Closes [Stand].
     *  7. Closes all registered [repositories][Repository].
     *  8. Removes a [Probe], if it was [installed][install].
     *
     * If the action set to run before closing throws, the method still closes the rest,
     * and then throws. If closing one of the parts listed above throws, the method still
     * closes the others, and then throws. The first failure is thrown, with the later ones
     * added to it as suppressed.
     */
    override fun close() {
        val isOpen = isOpen()
        var failure: Throwable? = null
        if (isOpen) {
            failure = runKeepingFailure(failure) { onBeforeClose?.accept(this) }
        }
        failure = runKeepingFailure(failure) { closeComponents(isOpen) }
        throwIfAny(failure)
    }

    /**
     * Closes the execution of asynchronous handlers, the buses, the repositories, and
     * the probe of this context.
     *
     * Closes each of them even if closing another one fails, and then throws the first
     * failure, with the later ones suppressed. A context that failed to close is no longer
     * open, so it cannot be closed again to retry.
     *
     * Closes the execution first. It waits for the asynchronous handlers that are still
     * running, and they need the buses to post their results.
     *
     * Shuts down the repositories last. Until then, the context keeps its name and its
     * entity state types, so another context cannot take them while the buses of this one
     * may still be open.
     *
     * @param wasOpen Tells if the context was open when the closing started.
     */
    private fun closeComponents(wasOpen: Boolean) {
        var failure: Throwable? = null
        if (wasOpen) {
            failure = runKeepingFailure(failure) { asyncExecution.close() }
        }
        for (component in listOf<Closeable>(commandBus, eventBus, broker, stand)) {
            failure = runKeepingFailure(failure) { component.closeIfOpen() }
        }
        if (wasOpen) {
            failure = runKeepingFailure(failure) { shutDownRepositories() }
        }
        if (hasProbe()) {
            failure = runKeepingFailure(failure) { removeProbe() }
        }
        if (wasOpen) {
            atDebug.log { closed(nameForLogging()) }
        }
        throwIfAny(failure)
    }

    override fun isOpen(): Boolean = commandBus.isOpen()

    /**
     * Obtains the name of this context to be used in log messages.
     */
    internal fun nameForLogging(): String =
        "${BoundedContext::class.java.simpleName} ${name().value}"

    /**
     * Closes all repositories.
     */
    private fun shutDownRepositories() {
        guard.shutDownRepositories()
    }

    /**
     * Returns the name of this Bounded Context.
     */
    override fun toString(): String = spec.name().value

    /**
     * Provides access to features of the context used internally by the framework.
     *
     * @throws SecurityException If called from outside the framework.
     */
    @Internal
    public fun internalAccess(): InternalAccess {
        allowOnlyFrameworkServer()
        return internalAccess
    }

    /**
     * Compares two bounded contexts by their names.
     */
    override fun compareTo(other: BoundedContext): Int =
        name().value.compareTo(other.name().value)

    /**
     * Installs the passed probe into this context.
     *
     * @throws IllegalStateException If another probe is already installed.
     * @throws IllegalArgumentException If the probe exposes a repository as an event
     *   dispatcher; the probe is then unregistered and not installed.
     * @throws InsufficientVisibilityError If an event dispatcher of the probe subscribes to
     *   an internal entity state that this context does not serve; the probe is then
     *   unregistered and not installed.
     * @see hasProbe
     * @see probe
     * @see removeProbe
     */
    public fun install(probe: Probe) {
        check(this.probe == null || probe == this.probe) {
            "Probe is already installed (`$probe`). Please remove previous probe first."
        }
        if (probe == this.probe) {
            return
        }
        probe.registerWith(this)
        val dispatchers = probe.eventDispatchers()
        checkProbeDispatchers(probe, dispatchers)
        commandBus.add(probe.commandListener())
        eventBus.add(probe.eventListener())
        dispatchers.forEach { registerEventDispatcher(it) }
        this.probe = probe
    }

    /**
     * Ensures that the given probe exposes no repository as an event dispatcher, and no
     * dispatcher that subscribes to an internal entity state that this context does not serve.
     *
     * If it does, unregisters the probe, so that it is left not installed. This check runs
     * before any listener or dispatcher of the probe is added, so none of them is left behind.
     */
    private fun checkProbeDispatchers(probe: Probe, dispatchers: Set<EventDispatcher>) {
        try {
            for (dispatcher in dispatchers) {
                checkNotRepository(dispatcher)
                checkSubscribedStates(dispatcher)
            }
        } catch (e: IllegalArgumentException) {
            runKeepingFailure(e) { probe.unregister() }
            throw e
        } catch (e: InsufficientVisibilityError) {
            runKeepingFailure(e) { probe.unregister() }
            throw e
        }
    }

    /**
     * Removes the currently installed probe, unregistering it with this context.
     *
     * @throws IllegalStateException If no probe was installed before.
     */
    public fun removeProbe() {
        val probe = checkNotNull(this.probe) { "Probe is not installed." }
        commandBus.remove(probe.commandListener())
        eventBus.remove(probe.eventListener())
        probe.eventDispatchers().forEach { unregisterEventDispatcher(it) }
        probe.unregister()
        this.probe = null
    }

    /**
     * Obtains the currently installed [Probe] or [Optional.empty] if no probe
     * is installed.
     */
    public fun probe(): Optional<Probe> = Optional.ofNullable(probe)

    /**
     * Returns `true` if a [Probe] is installed, `false` otherwise.
     */
    public fun hasProbe(): Boolean = probe != null

    /**
     * Returns `true` if another bounded context has the same name as this one,
     * `false` otherwise.
     */
    override fun equals(other: Any?): Boolean =
        this === other || (other is BoundedContext && name() == other.name())

    override fun hashCode(): Int = name().hashCode()

    /**
     * A diagnostic probe that can be [installed][install] into a Bounded Context
     * to collect information about the commands and events processed by it.
     */
    public interface Probe : ContextAware {

        /**
         * The listener of commands processed by the context.
         */
        public fun commandListener(): Listener<CommandEnvelope>

        /**
         * The listener of events processed by the context.
         */
        public fun eventListener(): Listener<EventEnvelope>

        /**
         * Obtains the event dispatchers exposed by the probe for gathering
         * additional information about the events.
         */
        public fun eventDispatchers(): Set<EventDispatcher>
    }

    /**
     * Provides access to features of [BoundedContext] used internally by the framework.
     */
    @Internal
    public inner class InternalAccess internal constructor() {

        init {
            // Java sees the `internal` constructor as `public`. The check keeps the code outside
            // the framework from creating an instance instead of calling `internalAccess()`.
            allowOnlyFrameworkServer()
        }

        /**
         * Obtains repositories of the context.
         *
         * @throws IllegalStateException If there are no repository entities of which have
         *   the passed state.
         */
        public fun getRepository(stateClass: Class<out EntityState<*>>): Repository<*, *> =
            guard.get(stateClass)

        /**
         * Finds a repository by the state class of entities.
         *
         * This method assumes that a repository for the given entity state class **is**
         * registered in this context. If there is no such repository, throws
         * an [IllegalStateException].
         *
         * If a repository is registered, the method returns it or [Optional.empty] if
         * the state of the requested entities is internal to this context.
         *
         * @param stateCls The class of the entity state managed by the resulting repository.
         * @return The requested repository or [Optional.empty] if the repository manages
         *   an internal entity.
         * @throws IllegalStateException If the requested repository is not registered.
         * @see VisibilityGuard
         */
        public fun findRepository(
            stateCls: Class<out EntityState<*>>
        ): Optional<Repository<*, *>> {
            // See if there is a repository for this state at all.
            check(guard.hasRepository(stateCls)) {
                "No repository found for the entity state class `${stateCls.sourceName()}`."
            }
            return guard.repositoryFor(stateCls)
        }

        /** Obtains an [IntegrationBroker] of this `BoundedContext`. */
        public fun broker(): IntegrationBroker = broker

        /**
         * Obtains the storage factory with which the repositories of this
         * `BoundedContext` create their storages.
         */
        public fun storageFactory(): StorageFactory = storageFactory

        /**
         * Obtains the domain context: this context, if it is a domain context,
         * or the domain context of this System context.
         *
         * @throws IllegalStateException If this System context does not know its domain
         *   context yet.
         */
        public fun domainContext(): BoundedContext = this@BoundedContext.domainContext()

        /**
         * Obtains the `Delivery` in which the repositories of this
         * `BoundedContext` register their inboxes.
         */
        public fun delivery(): Delivery = delivery

        /**
         * Obtains the transport through which the `IntegrationBroker` of this
         * `BoundedContext` exchanges messages with other contexts.
         */
        public fun transportFactory(): TransportFactory = transportFactory

        /**
         * Obtains the execution that runs the work of the asynchronous handlers of this
         * `BoundedContext`.
         */
        public fun asyncExecution(): AsyncExecution = asyncExecution
    }

    public companion object {

        /**
         * Creates a new builder for a single tenant `BoundedContext`.
         *
         * Add the returned builder to an [Application], which builds the context with
         * the technologies of its [ServerEnvironment].
         *
         * @param name The name of the built context.
         * @return A new builder instance.
         */
        @JvmStatic
        public fun singleTenant(name: String): BoundedContextBuilder =
            BoundedContextBuilder(ContextSpec.singleTenant(name))

        /**
         * Creates a new builder for a multi-tenant `BoundedContext`.
         *
         * Add the returned builder to an [Application], which builds the context with
         * the technologies of its [ServerEnvironment].
         *
         * @param name The name of the built context.
         * @return A new builder instance.
         */
        @JvmStatic
        public fun multiTenant(name: String): BoundedContextBuilder =
            BoundedContextBuilder(ContextSpec.multiTenant(name))

        /**
         * Ensures that the passed dispatcher is not a repository.
         *
         * A repository is added to a context only by [register], so that
         * the context and its application know the entity state type it serves.
         */
        private fun checkNotRepository(dispatcher: Any) {
            require(dispatcher !is Repository<*, *>) {
                "The dispatcher `$dispatcher` is a repository." +
                        " Add repositories to the builder of the context."
            }
        }

        /**
         * If the given `contextPart` is [ContextAware],
         * [unregisters][ContextAware.unregister] it from this context.
         */
        private fun unregisterIfAware(contextPart: Any) {
            if (contextPart is ContextAware && contextPart.isRegistered) {
                contextPart.unregister()
            }
        }

        /**
         * Returns the passed name with added suffix `" closed."`.
         */
        private fun closed(name: String): String = "$name closed."
    }
}
