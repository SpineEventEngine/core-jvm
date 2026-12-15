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

package io.spine.core;

import com.google.protobuf.Descriptors;
import com.google.protobuf.Message;
import io.spine.annotation.GeneratedMixin;
import io.spine.annotation.Internal;
import io.spine.validation.FieldAwareMessage;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;
import static io.spine.core.TypeUrlFields.withoutUrlPrefix;
import static io.spine.protobuf.AnyPacker.unpack;

/**
 * A mixin interface for the {@link MessageId} type.
 */
@GeneratedMixin
interface MessageIdMixin extends MessageIdOrBuilder, FieldAwareMessage {

    /**
     * Obtains the ID of the message.
     */
    default Message id() {
        return unpack(getId());
    }

    /**
     * Checks if the associated message is an event.
     */
    default boolean isEvent() {
        return getId().isSameTypeAs(EventId.getDefaultInstance());
    }

    /**
     * Obtains the {@link EventId} of the associated message.
     *
     * <p>Throws an {@link IllegalStateException} if the associated message is not an event.
     */
    default EventId asEventId() {
        checkState(isEvent(), "`%s` is not an event ID.",
                   withoutUrlPrefix(getId().getTypeUrl()));
        return unpack(getId(), EventId.class);
    }

    /**
     * Checks if the associated message is a command.
     */
    default boolean isCommand() {
        return getId().isSameTypeAs(CommandId.getDefaultInstance());
    }

    /**
     * Obtains the {@link CommandId} of the associated message.
     *
     * <p>Throws an {@link IllegalStateException} if the associated message is not a command.
     */
    default CommandId asCommandId() {
        checkState(isCommand(), "`%s` is not a command ID.",
                   withoutUrlPrefix(getId().getTypeUrl()));
        return unpack(getId(), CommandId.class);
    }

    /**
     * Creates a new instance copying ID and type name from this instance, and applying
     * the passed version.
     */
    @SuppressWarnings("ClassReferencesSubclass") // we want to encapsulate copy construction.
    default MessageId withVersion(Version version) {
        checkNotNull(version);
        return MessageId.newBuilder()
                        .setId(getId())
                        .setTypeName(getTypeName())
                        .setVersion(version)
                        .build();
    }

    @Override
    @Internal
    default Object readValue(Descriptors.FieldDescriptor field) {
        return switch (field.getIndex()) {
            case 0 -> getId();
            case 1 -> getTypeName();
            case 2 -> getVersion();
            default -> getField(field);
        };
    }
}
