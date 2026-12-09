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

import io.spine.system.server.SystemClient
import io.spine.util.runAll
import java.util.concurrent.atomic.AtomicReference

/**
 * A bounded context representing a user-specific domain model.
 *
 * The [BoundedContext] instances typically seen to the users
 * (i.e. built with a [BoundedContextBuilder]) are instances of this class.
 *
 * All the user interactions with the system (such as
 * [command posting][BoundedContext.commandBus],
 * [query processing][BoundedContext.InternalAccess.findRepository], etc.) happen
 * through an instance of this class. The repositories of the context are added with
 * its [BoundedContextBuilder].
 *
 * Each `DomainContext` has an associated
 * [SystemContext][io.spine.system.server.SystemContext], which manages the meta-information
 * about entities of this Bounded Context.
 *
 * @see io.spine.system.server.SystemContext
 */
internal class DomainContext private constructor(
    builder: BoundedContextBuilder,
    private val system: SystemClient
) : BoundedContext(builder) {

    /**
     * The action to run once this context and its System context are closed.
     *
     * Holds `null` until the action is [set][runAfterClose], and again once it has run,
     * so that the action runs once.
     */
    private val afterClose = AtomicReference<(() -> Unit)?>()

    override fun systemClient(): SystemClient = system

    /**
     * Returns this context, which is its own domain context.
     */
    override fun domainContext(): BoundedContext = this

    /**
     * Sets the action to run once this context and its System context are closed.
     *
     * [BoundedContextBuilder.build] sets an action that closes the application it
     * creates for a test-only context, since nothing else can reach that application. By the time
     * the action runs, the context is closed, so the application does not close it again.
     *
     * @throws IllegalStateException If an action is already set.
     */
    fun runAfterClose(action: () -> Unit) {
        check(afterClose.compareAndSet(null, action)) {
            "The context `$this` already has an action to run after it is closed."
        }
    }

    /**
     * Closes this context.
     *
     * Closes the System context as well, and then runs the action
     * [set][runAfterClose] to run after closing, if any. Each step is taken
     * even if an earlier one fails. The first failure is thrown, with the later ones added to it
     * as suppressed.
     */
    override fun close() {
        val action = afterClose.getAndSet(null)
        runAll(
            { super.close() },
            { system.closeSystemContext() },
            { action?.invoke() }
        )
    }

    companion object {

        /**
         * Creates a new domain context and initializes it.
         *
         * @param builder The builder of the context.
         * @param system The client of the System context of the created one.
         */
        fun newInstance(builder: BoundedContextBuilder, system: SystemClient): DomainContext {
            val result = DomainContext(builder, system)
            result.init()
            return result
        }
    }
}
