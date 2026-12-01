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

package io.spine.server.stand;

import com.google.protobuf.Message;
import io.spine.client.Target;
import io.spine.server.entity.EntityVisibility;
import io.spine.type.TypeUrl;

/**
 * An abstract base for {@code RequestValidator}s, that check
 * whether the {@link Target target} is supported.
 *
 * @param <M>
 *         the type of request
 */
abstract class AbstractTargetValidator<M extends Message> extends RequestValidator<M> {

    private final TypeRegistry typeRegistry;

    AbstractTargetValidator(TypeRegistry typeRegistry) {
        super();
        this.typeRegistry = typeRegistry;
    }

    boolean typeRegistryContains(Target target) {
        var typeUrl = getTypeOf(target);
        var result = typeRegistry.allTypes()
                                 .contains(typeUrl);
        return result;
    }

    /**
     * Tells if the target is a {@code PUBLIC} entity state.
     */
    boolean isPublicState(Target target) {
        var typeUrl = getTypeOf(target);
        var visibility = EntityVisibility.of(typeUrl.getMessageClass());
        return visibility.isPresent() && visibility.get()
                                                   .isPublic();
    }

    static TypeUrl getTypeOf(Target target) {
        var typeAsString = target.getType();
        return TypeUrl.parse(typeAsString);
    }
}
