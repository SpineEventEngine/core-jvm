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

/**
 * A mixin interface for {@link EventId}.
 */
@GeneratedMixin
interface EventIdMixin extends SignalId, FieldAwareMessage, EventIdOrBuilder {

    @Override
    default String value() {
        return getValue();
    }

    @Override
    @Internal
    default Object readValue(Descriptors.FieldDescriptor field) {
        if (0 == field.getIndex()) {
            return getValue();
        }
        return getField(field);
    }
}
