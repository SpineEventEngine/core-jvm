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
import io.spine.annotation.GeneratedMixin;
import io.spine.annotation.Internal;
import io.spine.validation.FieldAwareMessage;

import static io.spine.protobuf.Messages.isNotDefault;

/**
 * A mixin interface for the {@link Origin} message type.
 */
@GeneratedMixin
interface OriginMixin extends OriginOrBuilder, FieldAwareMessage {

    default MessageId messageId() {
        return getMessage();
    }

    /**
     * Obtains the root origin message ID.
     *
     * <p>The root message has no further origin, as it is produced by an actor.
     */
    default MessageId root() {
        var root = this;
        while (isNotDefault(root.getGrandOrigin())) {
            root = root.getGrandOrigin();
        }
        return root.messageId();
    }

    @Override
    @Internal
    default Object readValue(Descriptors.FieldDescriptor field) {
        return switch (field.getIndex()) {
            case 0 -> getMessage();
            case 1 -> getGrandOrigin();
            case 2 -> getActorContext();
            default -> getField(field);
        };
    }
}
