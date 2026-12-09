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

package io.spine.server.event

import com.google.protobuf.Message
import io.spine.base.EventMessage
import io.spine.core.ContractFor
import io.spine.server.BoundedContext
import io.spine.server.command.AbstractCommander
import io.spine.server.command.Command

/**
 * A Policy is a pattern for handling an incoming event and producing
 * one or more commands in response.
 *
 * ## Implementation Guide
 *
 * To implement a reaction, override the [whenever] method to define what command messages
 * should be produced in response to the incoming event.
 *
 * For example:
 *
 * ```kotlin
 * class NotifyOwnerPolicy : Policy<ItemOutOfStock>() {
 *
 *     @Command
 *     override fun whenever(event: ItemOutOfStock): Single<NotifyOwner> {
 *         // Produce a command.
 *     }
 * }
 * ```
 *
 * ### Returning one command
 *
 * To return one message, declare `Single<MyCommand>` as the return type of the [whenever] method.
 * Use the [Single.of][io.spine.server.tuple.Single.of] static factory.
 *
 * ### Returning more than one command
 *
 * To make your return type more readable, consider using the following classes from
 * the `io.spine.server.tuple` package:
 *  [Pair][io.spine.server.tuple.Pair],
 *  [Triplet][io.spine.server.tuple.Triplet], [Quartet][io.spine.server.tuple.Quartet],
 *  [Quintet][io.spine.server.tuple.Quintet], with the corresponding number of elements declared
 *  in the return type of the [whenever] method. For example, `Pair<MyCommand, MyOtherCommand>`.
 *
 *  For returning more than five commands, use `Iterable<Message>`, as usually.
 *
 * @param E the type of the event handled by this policy.
 */
public abstract class Policy<E : EventMessage> : AbstractCommander(), Whenever<E> {

    protected lateinit var context: BoundedContext

    init {
        // Ensure there is only one event receptor defined in a derived class.
        // Doing it here allows failing faster, before the dispatching schema is built.
        checkAcceptsOneEvent()
    }

    /**
     * Handles an event and produces zero or more command messages in response.
     *
     * ### API NOTE
     *
     * This method uses `Iterable<Message>` as the return type to support flexible command
     * response patterns. While policy implementations typically return command messages,
     * the broader `Message` type allows use of utility classes like
     * [Either][io.spine.server.tuple.Either]:
     *
     * ```
     * // Returning alternative commands:
     * EitherOf2<CreateOrder, UpdateInventory>
     *
     * // Multiple commands:
     * Pair<NotifyCustomer, UpdateStatus>
     * ```
     *
     * The [Either][io.spine.server.tuple.Either] hierarchy and tuple classes
     * ([Pair][io.spine.server.tuple.Pair], [Triplet][io.spine.server.tuple.Triplet], etc.)
     * implement `Iterable<Message>` rather than `Iterable<CommandMessage>`.
     * `Iterable<Message>` is the common supertype for them.
     *
     * For implementation examples and return type options, see the class-level documentation.
     */
    @ContractFor(handler = Command::class)
    protected abstract fun whenever(event: E): Iterable<Message>

    final override fun registerWith(context: BoundedContext) {
        super.registerWith(context)
        this.context = context
    }
}
