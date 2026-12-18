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
 * A mixin interface for the {@link DispatchOutcome} message type.
 */
@GeneratedMixin
interface DispatchOutcomeMixin extends DispatchOutcomeOrBuilder, FieldAwareMessage {

    @Override
    default Object readValue(FieldDescriptor field) {
        return switch (field.getIndex()) {
            case 0 -> getPropagatedSignal();
            case 1 -> getSuccess();
            case 2 -> getError();
            case 3 -> getInterrupted();
            case 4 -> getIgnored();
            default -> getField(field);
        };
    }

    /**
     * Determines whether the outcome is a rejection outcome.
     */
    default boolean hasRejection() {
        return hasSuccess() && getSuccess().hasRejection();
    }
}
