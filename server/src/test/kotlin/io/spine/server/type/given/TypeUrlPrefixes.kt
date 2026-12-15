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

package io.spine.server.type.given

import com.google.protobuf.Any
import com.google.protobuf.Empty
import com.google.protobuf.any
import com.google.protobuf.copy
import io.spine.base.EntityState
import io.spine.client.copy
import io.spine.core.EventId
import io.spine.core.copy
import io.spine.core.messageId
import io.spine.protobuf.AnyPacker.TYPE_URL_SEPARATOR
import io.spine.protobuf.AnyPacker.pack
import io.spine.server.delivery.InboxId
import io.spine.server.delivery.InboxMessage
import io.spine.server.delivery.copy
import io.spine.server.type.EventEnvelope
import io.spine.server.type.typeNameIn
import io.spine.system.server.event.entityStateChanged
import io.spine.testing.client.TestActorRequestFactory
import io.spine.testing.server.TestEventFactory
import io.spine.type.TypeName
import kotlin.reflect.KClass

/**
 * A type URL prefix that differs from the one `AnyPacker` writes.
 *
 * Data stored or sent by the earlier versions of the framework has this prefix.
 */
internal const val EARLIER_PREFIX = "type.spine.io"

/**
 * Returns the type URL that consists of [EARLIER_PREFIX] and this type name.
 */
internal fun TypeName.earlierUrl(): String = EARLIER_PREFIX + TYPE_URL_SEPARATOR + value()

/**
 * Returns this packed message with the type URL prefix replaced by [EARLIER_PREFIX].
 */
internal fun Any.withEarlierPrefix(): Any {
    val earlierUrl = TypeName.ofEnclosed(this).earlierUrl()
    return copy { typeUrl = earlierUrl }
}

/**
 * Returns this address in the form written by the earlier versions of the framework.
 *
 * It has a type URL instead of the type name of the target. This URL, and the one of
 * the packed ID, have [EARLIER_PREFIX].
 */
internal fun InboxId.inEarlierForm(): InboxId {
    val earlierUrl = typeNameIn(typeName).earlierUrl()
    val earlierId = entityId.id.withEarlierPrefix()
    return copy {
        typeName = earlierUrl
        entityId = entityId.copy { id = earlierId }
    }
}

/**
 * Returns this message with its address in the form written by the earlier versions
 * of the framework.
 */
internal fun InboxMessage.inEarlierForm(): InboxMessage =
    copy { inboxId = inboxId.inEarlierForm() }

/**
 * Creates an update of an entity with the given state type, received from another
 * context that writes type URLs with [EARLIER_PREFIX].
 */
internal fun earlierUpdateOf(state: KClass<out EntityState<*>>): EventEnvelope {
    val stateUrl = TypeName.of(state.java).earlierUrl()
    val update = entityStateChanged {
        entity = messageId {
            id = pack(Empty.getDefaultInstance()).withEarlierPrefix()
            typeUrl = stateUrl
        }
        // The default state of the given type.
        newState = any { typeUrl = stateUrl }
        signalId += messageId {
            id = pack(EventId.getDefaultInstance()).withEarlierPrefix()
            typeUrl = "example.org/example.Message"
        }
    }
    val events = TestEventFactory.newInstance(TestActorRequestFactory(EventEnvelope::class.java))
    val event = events.createEvent(update)
    return EventEnvelope.of(event.copy { context = context.copy { external = true } })
}
