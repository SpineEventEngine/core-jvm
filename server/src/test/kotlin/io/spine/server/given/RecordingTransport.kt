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

import com.google.protobuf.Any
import io.spine.core.Ack
import io.spine.core.BoundedContextName
import io.spine.server.integration.ExternalMessage
import io.spine.server.transport.ChannelId
import io.spine.server.transport.Publisher
import io.spine.server.transport.Subscriber
import io.spine.server.transport.TransportFactory
import io.spine.server.transport.memory.InMemoryTransportFactory
import java.util.Collections.synchronizedList

/**
 * An in-memory transport that remembers each published message, with the type of its channel.
 */
internal class RecordingTransport(
    private val delegate: InMemoryTransportFactory = InMemoryTransportFactory.newInstance()
) : TransportFactory by delegate {

    private val records = synchronizedList(mutableListOf<Published>())

    /**
     * The published messages, in the order of publishing.
     */
    val published: List<Published>
        get() = synchronized(records) { records.toList() }

    /**
     * The target types of the channels of the published messages, in the order
     * of publishing.
     */
    val publishedTypes: List<String>
        get() = published.map { it.channelType }

    override fun createPublisher(id: ChannelId): Publisher =
        RecordingPublisher(delegate.createPublisher(id))

    override fun createSubscriber(id: ChannelId): Subscriber = delegate.createSubscriber(id)

    /**
     * Records each published message, with the target type of its channel.
     */
    private inner class RecordingPublisher(
        private val publisher: Publisher
    ) : Publisher by publisher {

        override fun publish(id: Any, message: ExternalMessage): Ack {
            records.add(Published(publisher.id().targetType, message))
            return publisher.publish(id, message)
        }
    }

    /**
     * A message published through the transport.
     *
     * @property channelType The target type of the channel of the message.
     * @property message The published message.
     */
    data class Published(val channelType: String, val message: ExternalMessage) {

        /**
         * The name of the context that published the message.
         */
        val origin: BoundedContextName
            get() = message.boundedContextName
    }
}
