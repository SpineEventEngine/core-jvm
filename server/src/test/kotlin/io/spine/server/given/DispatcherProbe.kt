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

package io.spine.server.given

import io.spine.server.BoundedContext
import io.spine.server.bus.Listener
import io.spine.server.event.EventDispatcher
import io.spine.server.type.CommandEnvelope
import io.spine.server.type.EventEnvelope

/**
 * A probe that exposes the given dispatchers as its event dispatchers, in the given order.
 *
 * [Installing][BoundedContext.install] the probe registers the dispatchers with a context,
 * and [removing][BoundedContext.removeProbe] it unregisters them, the only way
 * a dispatcher leaves a context.
 */
internal class DispatcherProbe(vararg dispatchers: EventDispatcher) : BoundedContext.Probe {

    private val dispatchers: Set<EventDispatcher> = setOf(*dispatchers)

    /*
     * The listeners are kept in fields, so that `removeProbe()` removes from the buses
     * the same instances that `install()` added.
     */
    private val noOpCommands = Listener<CommandEnvelope> { }
    private val noOpEvents = Listener<EventEnvelope> { }
    private var context: BoundedContext? = null

    override fun registerWith(context: BoundedContext) {
        this.context = context
    }

    override fun isRegistered(): Boolean = context != null

    override fun unregister() {
        super.unregister()
        context = null
    }

    override fun commandListener(): Listener<CommandEnvelope> = noOpCommands

    override fun eventListener(): Listener<EventEnvelope> = noOpEvents

    override fun eventDispatchers(): Set<EventDispatcher> = dispatchers
}
