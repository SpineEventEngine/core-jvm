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

package io.spine.server.stand

import com.google.protobuf.Message
import io.spine.reflect.GenericTypeIndex
import io.spine.type.sourceName
import java.lang.reflect.Modifier
import com.google.protobuf.Any as AnyProto

/**
 * A policy for the messages of one Protobuf type on their way to a reader.
 *
 * Before a query, an Application Query, or a subscription returns a message of
 * the type [M], the filter gets the message and tells what the reader receives:
 *
 *  - the same message, to pass it as it is;
 *  - another message of the same type, for example, one with some fields cleared;
 *  - `null`, to remove the message.
 *
 * In Kotlin:
 * ```
 * class HideDrafts : ReadSideFilter<TaskView>() {
 *
 *     override fun filter(message: TaskView, context: ReadSideContext): TaskView? {
 *         val reader = context.actorContext.actor
 *         return if (message.draft && message.author != reader) null else message
 *     }
 * }
 * ```
 * In Java:
 * ```
 * final class HideDrafts extends ReadSideFilter<TaskView> {
 *
 *     @Override
 *     public @Nullable TaskView filter(TaskView message, ReadSideContext context) {
 *         var reader = context.getActorContext().getActor();
 *         var hidden = message.getDraft() && !message.getAuthor().equals(reader);
 *         return hidden ? null : message;
 *     }
 * }
 * ```
 *
 * ## Which messages a filter gets
 *
 * A query to an entity type returns the states of entities. A subscription to an entity
 * type delivers the states too, and a subscription to an event type delivers the messages
 * of events. An Application Query returns the `Response` message that its
 * [handler][io.spine.server.query.AppQueryHandler] creates. A filter gets those of them
 * that have its type.
 *
 * A filter created with [nested] set to `true` also gets the messages of its type that
 * the returned messages hold: in a field, in a repeated field, as a value of a map, or
 * packed as `Any`. The [context][ReadSideContext] tells which message holds the filtered
 * one, and in which field.
 *
 * ## Where a filter is added
 *
 * A filter [added to a Bounded Context][io.spine.server.BoundedContextBuilder.addReadSideFilter]
 * handles what the context returns to the queries and the subscriptions of clients.
 * It also handles the entity states that a process manager of the context reads with
 * [select()][io.spine.server.procman.ProcessManager.select], and the entity states that
 * a handler of an Application Query reads from the context.
 *
 * A filter [added to an application][io.spine.server.Application.Builder.addReadSideFilter]
 * handles what the gRPC services of the application return, after the filters of the context
 * that served the request. It also handles the response of an Application Query, which
 * no filter of a context gets. It does not handle what a process manager reads, and it
 * does not handle the entity states that a handler of an Application Query reads:
 * the handler gets them as the filters of their context left them.
 *
 * ## Who the reader is
 *
 * The [actor context][ReadSideContext.actorContext] of a call tells who reads. For a query
 * or a subscription of a client, it is the actor of the request. For a query of a process
 * manager, it is the actor of the command or the event that the process manager handles.
 * So a process manager gets what this actor may see. For an Application Query, and for
 * each read of its handler, it is the actor of the Application Query.
 * The [context][ReadSideContext.enclosingAppQuery] of a call tells if the read is made by
 * such a handler.
 *
 * ## Who caused the event
 *
 * A filter of an event message may also need to know about the event itself. If the message
 * goes to a subscriber, the [event context][ReadSideContext.eventContext] of a call is
 * the context of this event. For example, a filter can show an event only to the user who
 * caused it:
 * ```
 * class OwnEventsOnly : ReadSideFilter<TaskAssigned>() {
 *
 *     override fun filter(message: TaskAssigned, context: ReadSideContext): TaskAssigned? {
 *         val causedBy = context.eventContext?.actorContext()?.actor
 *         return if (causedBy == context.actorContext.actor) message else null
 *     }
 * }
 * ```
 *
 * ## The order of filters
 *
 * The filters of one message type run in the order of adding. Each of them gets the message
 * that the previous filter returned, and the first filter that returns `null` removes
 * the message.
 *
 * ## What the reader gets instead of a removed message
 *
 *  - The response to a query does not have the entity state. A handler of an Application
 *    Query does not get this state either.
 *  - The answer to an Application Query has no `Response` message.
 *  - A subscriber to an entity type gets the update telling that the entity matches
 *    the subscription no more. The update has the ID of the entity, so that a subscriber
 *    who got an earlier state can drop it.
 *  - A subscriber to an event type does not get the event.
 *  - A message that another one holds is taken out of it: the field is cleared, and
 *    the item of a repeated field or the entry of a map is removed.
 *
 * ## Threads and failures
 *
 * A filter is called on the thread that serves the query or delivers the update of
 * a subscription, so it should return quickly. Several threads may call it at the same time.
 *
 * If a filter throws, the reader does not get the message: the query fails, and the update
 * of the subscription is not delivered. If the failed query is a query of a process manager,
 * the process manager fails to handle its signal. An Application Query fails if a filter
 * throws on its response. If a filter throws on a read of its handler, the handler gets
 * [RefusedReadException][io.spine.server.query.RefusedReadException].
 *
 * The message that a filter returns is not validated, so a filter may clear a field that
 * is required.
 *
 * @param M The type of the messages that the filter handles.
 * @property nested Tells if the filter also handles the messages of its type that
 *   the returned messages hold.
 */
public abstract class ReadSideFilter<M : Message>
@JvmOverloads constructor(
    @get:JvmName("isNested")
    public val nested: Boolean = false
) {

    /**
     * The class of the messages that this filter handles.
     */
    internal val messageClass: Class<M> = messageClassOf(javaClass)

    /**
     * Tells in which form the given message reaches the reader.
     *
     * @param message The message that the read is about to return.
     * @param context The read that returns the message, and the place of the message in it.
     * @return The message for the reader, or `null` to remove the message.
     */
    public abstract fun filter(message: M, context: ReadSideContext): M?

    /**
     * The generic parameters of [ReadSideFilter].
     */
    private enum class GenericParameter(
        private val indexValue: Int
    ) : GenericTypeIndex<ReadSideFilter<*>> {

        /** The index of the generic type `<M>`. */
        MESSAGE(0);

        override fun index(): Int = indexValue
    }

    private companion object {

        /**
         * Obtains the class of the messages that a filter of the given class handles.
         *
         * @throws IllegalStateException If the class of the filter does not name a class of
         *   Protobuf messages as its type argument.
         */
        private fun <M : Message> messageClassOf(filterClass: Class<ReadSideFilter<M>>): Class<M> {
            val argument = GenericParameter.MESSAGE.argumentIn(filterClass)
            val concrete = !Modifier.isAbstract(argument.modifiers)
            check(concrete && argument != AnyProto::class.java) {
                "The read-side filter `${filterClass.sourceName()}` must name a class of Protobuf" +
                        " messages as its type argument. Got: `${argument.sourceName()}`."
            }
            @Suppress("UNCHECKED_CAST") // The argument is the one declared for `<M>`.
            return argument as Class<M>
        }
    }
}
