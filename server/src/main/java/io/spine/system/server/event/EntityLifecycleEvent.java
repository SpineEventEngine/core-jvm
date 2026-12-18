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

package io.spine.system.server.event;

import com.google.errorprone.annotations.Immutable;
import io.spine.annotation.GeneratedMixin;
import io.spine.annotation.Internal;
import io.spine.base.EventMessage;
import io.spine.core.MessageId;
import io.spine.type.TypeName;

import static io.spine.core.TypeUrlFields.typeNameIn;

/**
 * A common base for events describing the {@link io.spine.server.entity.Entity Entity} lifecycle.
 */
@Immutable
@GeneratedMixin
@Internal
public interface EntityLifecycleEvent extends EventMessage {

    MessageId getEntity();

    /**
     * Obtains the name of the type of the entity state.
     */
    default TypeName entityType() {
        return typeNameIn(getEntity().getTypeName());
    }
}
