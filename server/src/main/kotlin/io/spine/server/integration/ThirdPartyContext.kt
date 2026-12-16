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

package io.spine.server.integration

import com.google.protobuf.Any
import io.spine.base.EventMessage
import io.spine.base.Time.currentTime
import io.spine.core.ActorContext
import io.spine.core.BoundedContextName
import io.spine.core.BoundedContextNames.newName
import io.spine.core.UserId
import io.spine.core.actorContext
import io.spine.protobuf.AnyPacker.pack
import io.spine.server.Closeable
import io.spine.server.event.EventFactory
import io.spine.server.model.sourceName
import io.spine.server.transport.TransportFactory
import io.spine.util.Preconditions2.checkNotEmptyOrBlank
import java.util.concurrent.atomic.AtomicReference

/**
 * An external non-Spine-based upstream system.
 *
 * `ThirdPartyContext` represents an external system in an
 * [Application][io.spine.server.Application]. Events that occur in the external system are
 * converted into domain events, and passed to the Bounded Contexts of the application that
 * take them.
 *
 * A `ThirdPartyContext` is [added][io.spine.server.Application.Builder.add] to an application,
 * and can emit events once the application is built:
 * ```
 * val calendar = ThirdPartyContext.singleTenant("Calendar")
 * val application = application {
 *     serverEnvironment = environment
 *     add(singleTenantContext("Scheduling") { add(MeetingRepository()) })
 *     add(calendar)
 * }
 * calendar.emittedEvent(event, actor)
 * ```
 *
 * The events that a `ThirdPartyContext` emits go only to the Bounded Contexts that take them.
 * Client subscriptions to their types get none of them, and an event that no Bounded Context
 * takes goes nowhere. This is by design. An event of a third-party system is a fact of that
 * system, not of the application. It is input for the Bounded Contexts that take it, which turn
 * it into their own events and the states of their entities. A client subscribes to those, and
 * so sees what the application made of the event.
 *
 * A `ThirdPartyContext` serves no commands, queries, or subscriptions, so it is not one of
 * the [Bounded Contexts][io.spine.server.Application.contexts] of its application. It publishes
 * the events it emits through the transport of the application. Its name is the producer of
 * these events, so it must differ from the names of the other contexts of the application.
 *
 * The application [closes][close] the `ThirdPartyContext`, if it is still open, when
 * the application is closed.
 */
public class ThirdPartyContext private constructor(

    /**
     * The name of the third-party context, which is the producer of the events it emits.
     */
    @get:JvmSynthetic
    internal val name: BoundedContextName,

    /**
     * Tells if the third-party context is multi-tenant.
     */
    private val multiTenant: Boolean
) : Closeable {

    private val producerId: Any = pack(name)

    /**
     * The publisher of the emitted events, or `null` until the application is built.
     */
    private val publisher = AtomicReference<ThirdPartyPublisher?>()

    /**
     * Tells if an [Application][io.spine.server.Application] has [attached][attach] this
     * third-party context to its transport.
     *
     * A third-party context belongs to the application that attached it.
     */
    @get:JvmSynthetic
    internal val isAttached: Boolean
        get() = publisher.get() != null

    /**
     * Makes this third-party context publish the events it emits through the given transport.
     *
     * The [Application][io.spine.server.Application] calls this method when it is built.
     *
     * @param transport The transport of the application.
     * @throws IllegalStateException If the context is already attached.
     */
    @JvmSynthetic
    internal fun attach(transport: TransportFactory) {
        check(publisher.compareAndSet(null, ThirdPartyPublisher(name, transport))) {
            "The third-party context `${name.value}` is already attached to an application."
        }
    }

    /**
     * Emits an event from the third-party system.
     *
     * If another Context needs the event, posts it to that Context. Does nothing if
     * no Context needs it. Client subscriptions do not get the event, as
     * the [class documentation][ThirdPartyContext] explains.
     *
     * The caller is required to supply the tenant ID via the `ActorContext.tenant_id` if
     * this Context is multi-tenant.
     *
     * @param eventMessage The event.
     * @param actorContext The info about the actor, a user or a software component,
     *   who emits the event.
     * @throws IllegalStateException If the application of this context is not built yet,
     *   or this context is closed.
     */
    public fun emittedEvent(eventMessage: EventMessage, actorContext: ActorContext) {
        val target = openPublisher()
        checkTenant(actorContext, eventMessage)
        val eventFactory = EventFactory.forImport(actorContext, producerId)
        val event = eventFactory.createEvent(eventMessage)
        target.publish(event)
    }

    /**
     * Emits an event from the third-party system.
     *
     * If another Context needs the event, posts it to that Context. Does nothing if
     * no Context needs it. Client subscriptions do not get the event, as
     * the [class documentation][ThirdPartyContext] explains.
     *
     * This overload may only be used for single-tenant third-party contexts. If this Context is
     * multi-tenant, this method throws an exception.
     *
     * @param eventMessage The event.
     * @param userId The ID of the actor, a user or a software component, who emits the event.
     * @throws IllegalStateException If the application of this context is not built yet,
     *   or this context is closed.
     */
    public fun emittedEvent(eventMessage: EventMessage, userId: UserId) {
        val actorContext = actorContext {
            actor = userId
            timestamp = currentTime()
        }
        emittedEvent(eventMessage, actorContext)
    }

    /**
     * Closes this Context and cleans up underlying resources.
     *
     * Attempts of emitting an event from a closed Context result in an exception.
     * Does nothing if the application of this context is not built yet.
     */
    override fun close() {
        publisher.get()?.close()
    }

    /**
     * Tells if the application of the context is built, and the context is not closed.
     */
    override fun isOpen(): Boolean = publisher.get()?.isOpen ?: false

    /**
     * Obtains the publisher of the emitted events.
     *
     * @throws IllegalStateException If the application of the context is not built yet,
     *   or the context is closed.
     */
    private fun openPublisher(): ThirdPartyPublisher {
        val attached = checkNotNull(publisher.get()) {
            "The application of the third-party context `${name.value}` is not built yet." +
                    " Please add the context to an `Application`, and build the application."
        }
        check(attached.isOpen) {
            "The third-party context `${name.value}` is closed."
        }
        return attached
    }

    /**
     * Checks that the given actor context has a tenant if this context is multi-tenant,
     * and has none if it is single-tenant.
     *
     * @throws IllegalArgumentException If the tenancy of the actor context does not fit.
     */
    private fun checkTenant(actorContext: ActorContext, event: EventMessage) {
        val tenantSupplied = actorContext.hasTenantId()
        val contextName = name.value
        val eventType = event.javaClass.sourceName()
        if (multiTenant) {
            require(tenantSupplied) {
                "Cannot post `$eventType` into a third-party multi-tenant context" +
                        " `$contextName`. No tenant ID supplied."
            }
        } else {
            require(!tenantSupplied) {
                "Cannot post `$eventType` into a third-party single-tenant context" +
                        " `$contextName`. Tenant ID must NOT be supplied."
            }
        }
    }

    public companion object {

        /**
         * Creates a new single-tenant instance of `ThirdPartyContext` with the given name.
         *
         * The context can emit events once the [Application][io.spine.server.Application]
         * to which it is [added][io.spine.server.Application.Builder.add] is built.
         *
         * @param name The name of the context representing a part of
         *   a third-party system.
         */
        @JvmStatic
        public fun singleTenant(name: String): ThirdPartyContext =
            newContext(name, multiTenant = false)

        /**
         * Creates a new multi-tenant instance of `ThirdPartyContext` with the given name.
         *
         * The context can emit events once the [Application][io.spine.server.Application]
         * to which it is [added][io.spine.server.Application.Builder.add] is built.
         *
         * @param name The name of the context representing a part of
         *   a third-party system.
         */
        @JvmStatic
        public fun multiTenant(name: String): ThirdPartyContext =
            newContext(name, multiTenant = true)

        private fun newContext(name: String, multiTenant: Boolean): ThirdPartyContext {
            checkNotEmptyOrBlank(name)
            return ThirdPartyContext(newName(name), multiTenant)
        }
    }
}
