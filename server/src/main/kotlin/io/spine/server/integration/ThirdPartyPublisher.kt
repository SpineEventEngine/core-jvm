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

import io.spine.core.BoundedContextName
import io.spine.core.Event
import io.spine.protobuf.AnyPacker.pack
import io.spine.server.Closeable
import io.spine.server.transport.MessageChannel.channelIdFor
import io.spine.server.transport.PublisherHub
import io.spine.server.transport.TransportFactory

/**
 * Publishes the events of a [ThirdPartyContext] to the Bounded Contexts that take them.
 *
 * Each event goes to the channel of its type, where the integration brokers of the contexts
 * that take the events of the type listen. The name of the third-party context is the origin
 * of the published messages. The publisher publishes every event it is given, so it needs
 * no requests for the events from other contexts.
 *
 * @param origin The name of the third-party context.
 * @param transport The transport that delivers the events.
 */
internal class ThirdPartyPublisher(
    private val origin: BoundedContextName,
    transport: TransportFactory
) : Closeable {

    /**
     * The channels of the published event types.
     */
    private val publishers = PublisherHub(transport)

    @Volatile
    private var open = true

    /**
     * Publishes the given event to the channel of its type.
     *
     * @throws IllegalStateException If the publisher is closed.
     */
    fun publish(event: Event) {
        checkOpen()
        val channel = channelIdFor(event.enclosedTypeUrl())
        val message = ExternalMessages.of(event, origin)
        publishers.get(channel).publish(pack(event.id), message)
    }

    override fun isOpen(): Boolean = open

    /**
     * Closes the channels of the published event types.
     */
    override fun close() {
        open = false
        publishers.close()
    }

    override fun toString(): String = "`ThirdPartyPublisher` of `${origin.value}`"
}
