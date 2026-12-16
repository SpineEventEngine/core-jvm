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

import io.spine.base.EventMessage
import io.spine.server.bus.MessageDispatcher
import io.spine.server.model.sourceName
import io.spine.string.joinBackticked

/**
 * An interface common to classes that produce zero or more messages in response
 * to an incoming event.
 *
 * An implementing class receives exactly one type of event, [E].
 * [Reaction] and [Policy] check it when they are created.
 *
 * The interface does not define functions to allow `protected abstract`
 * methods in the implementing abstract classes to avoid overexposure of
 * the message processing.
 *
 * @param E the type of the event to be processed.
 */
public interface Whenever<E : EventMessage> : EventReceiver

/**
 * Ensures that the [dispatcher] of this class accepts exactly one event.
 *
 * @throws IllegalStateException otherwise.
 */
context(dispatcher: MessageDispatcher<*, *>)
internal fun Whenever<*>.checkAcceptsOneEvent() {
    val events = if (dispatcher is EventDispatcherDelegate) {
        dispatcher.events()
    } else {
        dispatcher.messageClasses()
    }
    check(events.size == 1) {
        val accepted = if (events.isEmpty()) {
            "none"
        } else {
            "${events.size}: [${events.joinBackticked()}]"
        }
        "The class `${javaClass.sourceName()}` should accept exactly one event," +
                " but it accepts $accepted." +
                " Please make the `whenever()` method its only receptor."
    }
}
