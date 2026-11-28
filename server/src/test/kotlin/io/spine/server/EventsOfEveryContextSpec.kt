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

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.spine.core.Subscribe
import io.spine.server.bus.Listener
import io.spine.server.event.AbstractEventReactor
import io.spine.server.event.AbstractEventSubscriber
import io.spine.server.event.EventDispatcher
import io.spine.server.event.Just
import io.spine.server.event.NoReaction
import io.spine.server.event.React
import io.spine.server.type.CommandEnvelope
import io.spine.server.type.EventEnvelope
import io.spine.system.server.SystemBoundedContexts.systemOf
import io.spine.test.subscriptionservice.ReportId
import io.spine.test.subscriptionservice.event.ReportSent
import io.spine.test.subscriptionservice.event.reportSent
import io.spine.testing.client.TestActorRequestFactory
import io.spine.testing.server.TestEventFactory
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Checks that a receptor takes the events of its type no matter which Bounded Context
 * posts them, while a System context takes only the events of its own.
 */
@DisplayName("A receptor should take the events of its type")
internal class EventsOfEveryContextSpec {

    private val events = TestEventFactory.newInstance(TestActorRequestFactory(javaClass))

    /**
     * The application built by the current test, closed after it.
     */
    private lateinit var app: Application

    @AfterEach
    fun closeApplication() {
        if (::app.isInitialized) {
            app.close()
        }
    }

    @Test
    fun `posted in its own context and in another context`() {
        val subscriber = ReportSubscriber()
        val reactor = ReportReactor()
        app = newApplication(
            singleTenantContext(RECEIVING) {
                addEventDispatcher(subscriber)
                addEventDispatcher(reactor)
            },
            singleTenantContext(SENDING) {}
        )
        val own = newReport()
        val other = newReport()

        post(own, app.context(RECEIVING))
        post(other, app.context(SENDING))

        subscriber.reports shouldContainExactlyInAnyOrder listOf(own, other)
        reactor.reports shouldContainExactlyInAnyOrder listOf(own, other)
    }

    @Test
    fun `posted by several contexts, once for each event`() {
        val inFirst = ReportSubscriber()
        val inThird = ReportSubscriber()
        app = newApplication(
            singleTenantContext(FIRST) { addEventDispatcher(inFirst) },
            singleTenantContext(SECOND) {},
            singleTenantContext(THIRD) { addEventDispatcher(inThird) }
        )
        val fromFirst = newReport()
        val fromSecond = newReport()

        post(fromFirst, app.context(FIRST))
        post(fromSecond, app.context(SECOND))

        inFirst.reports shouldContainExactlyInAnyOrder listOf(fromFirst, fromSecond)
        inThird.reports shouldContainExactlyInAnyOrder listOf(fromFirst, fromSecond)
    }

    @Test
    fun `from other contexts, after a probe that takes the type is removed`() {
        val subscriber = ReportSubscriber()
        app = newApplication(
            singleTenantContext(RECEIVING) { addEventDispatcher(subscriber) },
            singleTenantContext(SENDING) {}
        )
        val receiving = app.context(RECEIVING)
        receiving.install(DispatcherProbe(ReportSubscriber()))
        receiving.removeProbe()
        val other = newReport()

        post(other, app.context(SENDING))

        subscriber.reports shouldContainExactly listOf(other)
    }

    @Test
    fun `from other contexts no more, after the probe that took them is removed`() {
        val probed = ReportSubscriber()
        app = newApplication(
            singleTenantContext(RECEIVING) {},
            singleTenantContext(SENDING) {}
        )
        val receiving = app.context(RECEIVING)
        receiving.install(DispatcherProbe(probed))
        val beforeRemoval = newReport()
        post(beforeRemoval, app.context(SENDING))
        receiving.removeProbe()
        val afterRemoval = newReport()

        post(afterRemoval, app.context(SENDING))

        probed.reports shouldContainExactly listOf(beforeRemoval)
    }

    @Test
    fun `from other contexts, after a dispatcher that was never registered is unregistered`() {
        val subscriber = ReportSubscriber()
        app = newApplication(
            singleTenantContext(RECEIVING) { addEventDispatcher(subscriber) },
            singleTenantContext(SENDING) {}
        )
        app.context(RECEIVING)
            .internalAccess()
            .broker()
            .unregister(ReportSubscriber())
        val other = newReport()

        post(other, app.context(SENDING))

        subscriber.reports shouldContainExactly listOf(other)
    }

    @Test
    fun `but not those that came from another context and are passed to the broker again`() {
        val subscriber = ReportSubscriber()
        app = newApplication(
            singleTenantContext(RECEIVING) { addEventDispatcher(subscriber) },
            singleTenantContext(SENDING) {}
        )
        val event = events.createEvent(newReport())
        val received = event.toBuilder()
            .setContext(event.context.toBuilder().setExternal(true))
            .build()

        app.context(SENDING)
            .internalAccess()
            .broker()
            .publish(EventEnvelope.of(received))

        subscriber.reports.shouldBeEmpty()
    }

    @Test
    fun `posted in its own context only, if the receptor is in a System context`() {
        val subscriber = ReportSubscriber()
        app = newApplication(
            singleTenantContext(RECEIVING) {},
            singleTenantContext(SENDING) {}
        )
        val system = systemOf(app.context(RECEIVING))
        system.registerEventDispatcher(subscriber)
        val own = newReport()
        val fromOtherContext = newReport()
        val fromOtherSystem = newReport()

        post(own, system)
        post(fromOtherContext, app.context(SENDING))
        post(fromOtherSystem, systemOf(app.context(SENDING)))

        subscriber.reports shouldContainExactly listOf(own)
    }

    private fun newApplication(vararg builders: BoundedContextBuilder): Application =
        application {
            serverEnvironment = serverEnvironment {}
            builders.forEach { add(it) }
        }

    private fun post(report: ReportSent, context: BoundedContext) {
        context.eventBus().post(events.createEvent(report))
    }

    private companion object {

        const val RECEIVING = "EventsOfEveryContextReceiving"
        const val SENDING = "EventsOfEveryContextSending"
        const val FIRST = "EventsOfEveryContextFirst"
        const val SECOND = "EventsOfEveryContextSecond"
        const val THIRD = "EventsOfEveryContextThird"

        fun newReport(): ReportSent = reportSent { id = ReportId.generate() }
    }

    /**
     * A probe that exposes the given dispatcher as its only event dispatcher.
     */
    private class DispatcherProbe(private val dispatcher: EventDispatcher) : BoundedContext.Probe {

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

        override fun eventDispatchers(): Set<EventDispatcher> = setOf(dispatcher)
    }

    /**
     * Remembers the reports it receives.
     */
    private class ReportSubscriber : AbstractEventSubscriber() {

        private val received = mutableListOf<ReportSent>()

        /**
         * The received reports, in the order of receiving.
         */
        val reports: List<ReportSent>
            get() = received.toList()

        @Subscribe
        internal fun on(event: ReportSent) {
            received.add(event)
        }
    }

    /**
     * Remembers the reports to which it reacts.
     */
    private class ReportReactor : AbstractEventReactor() {

        private val received = mutableListOf<ReportSent>()

        /**
         * The reports to which the reactor reacted, in the order of receiving.
         */
        val reports: List<ReportSent>
            get() = received.toList()

        @React
        internal fun on(event: ReportSent): Just<NoReaction> {
            received.add(event)
            return Just.noReaction
        }
    }
}

/**
 * Obtains the context of the application with the given name.
 */
private fun Application.context(name: String): BoundedContext =
    contexts().single { it.name().value == name }
