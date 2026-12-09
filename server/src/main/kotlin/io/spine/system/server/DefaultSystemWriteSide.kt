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

package io.spine.system.server

import com.google.errorprone.annotations.CanIgnoreReturnValue
import io.spine.base.EventMessage
import io.spine.core.Event
import io.spine.core.Origin
import io.spine.core.UserId
import io.spine.core.Versions
import io.spine.grpc.StreamObservers.noOpObserver
import io.spine.system.server.SystemEventFactory.forMessage

/**
 * The default implementation of [SystemWriteSide].
 */
internal class DefaultSystemWriteSide(private val system: SystemContext) : SystemWriteSide {

    @CanIgnoreReturnValue
    override fun postEvent(systemEvent: EventMessage, origin: Origin): Event {
        val event = event(systemEvent, origin)
        val config = system.config
        if (config.postEventsInParallel()) {
            config.postingExecutor().execute { postEvent(event) }
        } else {
            postEvent(event)
        }
        return event
    }

    private fun event(message: EventMessage, origin: Origin): Event {
        val factory = forMessage(message, origin, system.isMultiTenant)
        return factory.createEvent(message, Versions.zero())
    }

    private fun postEvent(event: Event) {
        system.eventBus()
            .post(event, noOpObserver())
    }

    override fun features(): SystemFeatures = system.config

    companion object {

        /**
         * The ID of the user that is used for generating system commands and events.
         */
        @JvmField
        val SYSTEM_USER: UserId = UserId.newBuilder()
            .setValue("SYSTEM")
            .build()
    }
}
