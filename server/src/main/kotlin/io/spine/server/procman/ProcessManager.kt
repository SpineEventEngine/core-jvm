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

package io.spine.server.procman

import io.spine.annotation.VisibleForTesting
import io.spine.base.EntityState
import io.spine.base.ProcessManagerState
import io.spine.core.ActorContext
import io.spine.logging.WithLogging
import io.spine.server.BoundedContext
import io.spine.server.command.Assign
import io.spine.server.command.Command
import io.spine.server.command.CommandProducer
import io.spine.server.command.DoNothing
import io.spine.server.dispatch.DispatchOutcome
import io.spine.server.dispatch.DispatchOutcomes.ignored
import io.spine.server.entity.SignalDispatchingEntity
import io.spine.server.event.React
import io.spine.server.model.Receptors
import io.spine.server.procman.model.ProcessManagerClass
import io.spine.server.procman.model.ProcessManagerClass.asProcessManagerClass
import io.spine.server.query.Querying
import io.spine.server.query.QueryingClient
import io.spine.server.type.CommandEnvelope
import io.spine.server.type.EventEnvelope
import io.spine.server.type.SignalEnvelope
import io.spine.util.Exceptions.newIllegalStateException
import io.spine.validation.ValidatingBuilder

/**
 * A central processing unit used to maintain the state of the business process and determine
 * the next processing step based on intermediate results.
 *
 * A process manager reacts to domain events in a cross-aggregate, eventually consistent manner.
 *
 * Event- and command-handling methods are invoked by the [ProcessManagerRepository]
 * that manages instances of a process manager class.
 *
 * When the repository [journals][ProcessManagerRepository.recordEventHistory]
 * the emitted events, a process manager may consult its recent event history via the
 * inherited [eventHistoryBackward] and [eventHistoryContains].
 *
 * For more information on Process Managers, please see:
 *  - [Process Manager Pattern][pm-pattern]
 *  - [Clarifying the Saga pattern][saga-pattern] — the difference between
 *    Process Manager and Saga
 *  - [Are Sagas and Workflows the same...][sagas-workflows]
 *  - [CQRS Journey Guide: A Saga on Sagas][cqrs-journey]
 *
 * [pm-pattern]: http://www.enterpriseintegrationpatterns.com/patterns/messaging/ProcessManager.html
 * [saga-pattern]: http://web.archive.org/web/20161205130022/http://kellabyte.com/2012/05/30/clarifying-the-saga-pattern/
 * [sagas-workflows]: https://dzone.com/articles/are-sagas-and-workflows-same-t
 * [cqrs-journey]: https://msdn.microsoft.com/en-us/library/jj591569.aspx
 *
 * @param I The type of the process manager IDs.
 * @param S The type of the process manager state.
 * @param B The type of the builders for the process manager state.
 */
@Receptors(Assign::class, Command::class, React::class)
public abstract class ProcessManager<I : Any,
                                     S : ProcessManagerState<I>,
                                     B : ValidatingBuilder<S>> :
    SignalDispatchingEntity<I, S, B>,
    CommandProducer,
    Querying,
    WithLogging {

    /**
     * The context in which this process manager is executed.
     *
     * May be `null` if the process manager is not yet attached to a context.
     */
    private var context: BoundedContext? = null

    /**
     * The actor context of the signal that this process manager handles at the moment,
     * or `null` if it handles no signal.
     */
    private var signalActor: ActorContext? = null

    /**
     * Creates a new instance.
     */
    protected constructor() : super()

    /**
     * Creates a new instance.
     *
     * @param id An ID for the new instance.
     */
    protected constructor(id: I) : super(id)

    /**
     * Assigns the passed bounded context to this process manager.
     */
    internal fun injectContext(context: BoundedContext) {
        val current = this.context
        if (current != null) {
            throw newIllegalStateException(
                "The process manager `%s` is already placed into the Bounded Context `%s`.",
                toString(),
                current.name()
            )
        }
        this.context = context
    }

    /**
     * Returns a new instance of [QueryingClient] for querying the state of entities
     * of the specified type.
     *
     * While the process manager handles a command or an event, the client reads on behalf of
     * the actor of this signal: its queries have the actor, the tenant, and the time zone of
     * the signal. The entity states pass
     * the [read-side filters][io.spine.server.stand.ReadSideFilter] of the Bounded Context,
     * so the process manager gets what this actor may see. If a filter removes a state,
     * the client does not return it. If a filter fails, the call of the client throws.
     *
     * When the process manager handles no signal, the client reads on behalf of
     * the process manager itself. In a multi-tenant context, it then reads the entity states
     * of the current tenant.
     *
     * @param P The type of the entity state.
     * @param type The entity state type.
     * @return A new instance of `QueryingClient`.
     */
    override fun <P : EntityState<*>> select(type: Class<P>): QueryingClient<P> {
        val context = checkNotNull(context) {
            "The process manager `$this` is not attached to a Bounded Context yet."
        }
        val actor = signalActor
        return if (actor != null) {
            QueryingClient(context, type, actor)
        } else {
            QueryingClient(context, type, toString())
        }
    }

    /**
     * Runs the given block, which handles the given signal, so that [select] called from
     * the block reads on behalf of the actor of the signal.
     */
    private inline fun <R> handling(signal: SignalEnvelope<*, *, *>, block: () -> R): R {
        val previous = signalActor
        signalActor = signal.actorContext()
        try {
            return block()
        } finally {
            signalActor = previous
        }
    }

    /**
     * Obtains the [DoNothing] command message.
     *
     * A [commanding][Command] method that reacts to an event or a rejection returns this
     * command if there is no value for the domain to produce an actual command in response.
     * A method that substitutes a command cannot return it, as it must produce
     * another command.
     *
     * This command is never posted.
     */
    protected fun doNothing(): DoNothing = DoNothing.getDefaultInstance()

    final override fun modelClass(): ProcessManagerClass<*> = asProcessManagerClass(javaClass)

    override fun thisClass(): ProcessManagerClass<*> =
        super.thisClass() as ProcessManagerClass<*>

    /**
     * Obtains the builder of the process manager state.
     *
     * In `ProcessManager`, this method must be called from an event reactor, a rejection
     * reactor, or a command assignee.
     *
     * Marked [VisibleForTesting] to allow package-local use of this method in tests.
     * It does not affect the visibility for inheritors that stay `protected`
     * as originally defined in parents.
     *
     * @throws IllegalStateException If the method is called from outside an event/rejection
     *   reactor or a command assignee.
     */
    @VisibleForTesting
    final override fun builder(): B = super.builder()

    /**
     * Dispatches the command to the handling method.
     *
     * @param command The envelope with the command to dispatch.
     * @return The outcome with the events generated as the result of handling the command,
     *   *if* the process manager *handles* the command; the outcome of the substitution,
     *   if the process manager substitutes the command.
     */
    override fun dispatchCommand(command: CommandEnvelope): DispatchOutcome = handling(command) {
        val thisClass: ProcessManagerClass<*> = thisClass()
        val commandClass = command.messageClass()
        when {
            thisClass.handlesCommand(commandClass) ->
                thisClass.receptorOf(command)
                    .invoke(this, command)

            thisClass.substitutesCommand(commandClass) ->
                thisClass.commanderOf(command)
                    .invoke(this, command)

            else ->
                // We could not normally get here since the dispatching table is a union
                // of handled and substituted commands.
                throw newIllegalStateException(
                    "ProcessManager `%s` neither handled nor transformed the command " +
                            "(id: `%s` class: `%s`).",
                    this,
                    command.id(),
                    commandClass
                )
        }
    }

    /**
     * Dispatches an event to the handling method.
     *
     * @param event The envelope with the event.
     * @return One of the following:
     *  - the outcome with produced events if the process manager chooses to react
     *    on the event;
     *  - an empty outcome if the process manager chooses *NOT* to react on the event;
     *  - an empty outcome if the process manager generates one or more commands
     *    in response to the event.
     */
    override fun dispatchEvent(event: EventEnvelope): DispatchOutcome = handling(event) {
        val thisClass: ProcessManagerClass<*> = thisClass()
        val eventClass = event.messageClass()
        val reactorMethod = thisClass.reactorOf(event)
        when {
            thisClass.reactsOnEvent(eventClass) && reactorMethod.isPresent ->
                reactorMethod.get().invoke(this, event)

            else -> {
                val commanderMethod = thisClass.commanderOf(event)
                if (thisClass.producesCommandsOn(eventClass) && commanderMethod.isPresent) {
                    commanderMethod.get().invoke(this, event)
                } else {
                    logger().atDebug().log {
                        "The process manager `$thisClass` filtered out and ignored the" +
                                " event `${event.messageClass()}` with ID `${event.id().value()}`."
                    }
                    ignored(thisClass, event)
                }
            }
        }
    }

    override fun missingTxMessage(): String =
        "`ProcessManager` modification is not available this way." +
                " Please modify the state from a command handling (`@Assign`)" +
                " or event reacting (`@React`) method."
}
