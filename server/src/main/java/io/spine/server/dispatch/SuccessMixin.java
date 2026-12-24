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

package io.spine.server.dispatch;

import com.google.protobuf.Descriptors.FieldDescriptor;
import io.spine.annotation.GeneratedMixin;
import io.spine.validation.FieldAwareMessage;

/**
 * A mixin interface for the {@link Success} message type.
 */
@GeneratedMixin
interface SuccessMixin extends SuccessOrBuilder, FieldAwareMessage {

    @Override
    default Object readValue(FieldDescriptor field) {
        return switch (field.getIndex()) {
            case 0 -> getProducedEvents();
            case 1 -> getProducedCommands();
            case 2 -> getRejection();
            default -> getField(field);
        };
    }

    /**
     * Determines if the outcome has any produced events.
     *
     * @implNote Prefer using this method over the generated {@code hasProducedEvents}
     *         while the latter only checks if the message is set.
     */
    default boolean hasEvents() {
        return hasProducedEvents() && getProducedEvents().getEventCount() > 0;
    }

    /**
     * Determines if the outcome has any produced commands.
     *
     * @implNote Prefer using this method over the generated {@code hasProducedCommands}
     *         while the latter only checks if the message is set.
     */
    default boolean hasCommands() {
        return hasProducedCommands() && getProducedCommands().getCommandCount() > 0;
    }
}
