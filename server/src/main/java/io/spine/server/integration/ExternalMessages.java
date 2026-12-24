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

package io.spine.server.integration;

import com.google.protobuf.Message;
import com.google.protobuf.StringValue;
import io.spine.annotation.Internal;
import io.spine.base.Identifier;
import io.spine.core.BoundedContextName;
import io.spine.core.Event;
import io.spine.protobuf.AnyPacker;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Utilities for working with {@linkplain ExternalMessage external messages}.
 */
@Internal
final class ExternalMessages {

    /** Prevents instantiation of this utility class. */
    private ExternalMessages() {
    }

    /**
     * Wraps the instance of {@link Event} into an {@code ExternalMessage}.
     *
     * @param event
     *         the event to wrap
     * @param origin
     *         the name of the Bounded Context in which the event was created
     * @return the external message wrapping the given event
     */
    static ExternalMessage of(Event event, BoundedContextName origin) {
        checkNotNull(event);
        checkNotNull(origin);

        var result = of(event.getId(), event, origin);
        return result;
    }

    /**
     * Wraps the instance of {@link ExternalEventsWanted} into an {@code ExternalMessage}.
     *
     * @param request
     *         the request to wrap
     * @param origin
     *         the name of Bounded Context in which the request was created
     * @return the external message wrapping the given request
     */
    static ExternalMessage of(ExternalEventsWanted request, BoundedContextName origin) {
        checkNotNull(request);
        checkNotNull(origin);

        var result = of(generateId(), request, origin);
        return result;
    }

    /**
     * Wraps the instance of {@link BoundedContextOnline} into an {@code ExternalMessage}.
     *
     * @param notification
     *         the notification to wrap
     * @return the external message wrapping the given notification
     */
    static ExternalMessage of(BoundedContextOnline notification) {
        checkNotNull(notification);
        var result = of(generateId(), notification, notification.getContext());
        return result;
    }

    private static StringValue generateId() {
        var result = StringValue.of(Identifier.newUuid());
        return result;
    }

    private static ExternalMessage of(Message id, Message message, BoundedContextName origin) {
        var packedId = Identifier.pack(id);
        var packedMessage = AnyPacker.pack(message);

        var result = ExternalMessage.newBuilder()
                .setId(packedId)
                .setOriginalMessage(packedMessage)
                .setBoundedContextName(origin)
                .build();
        return result;
    }
}
