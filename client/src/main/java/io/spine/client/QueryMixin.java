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

package io.spine.client;

import com.google.errorprone.annotations.Immutable;
import io.spine.annotation.GeneratedMixin;
import io.spine.type.KnownTypes;
import io.spine.type.TypeName;

import static com.google.common.base.Preconditions.checkState;

/**
 * Useful methods for {@code Query}.
 */
@Immutable
@GeneratedMixin
public interface QueryMixin extends QueryOrBuilder {

    /**
     * Obtains the name of the Protobuf type of the query target.
     *
     * @throws IllegalStateException
     *         if the {@code Target} type is unknown to the application.
     */
    default TypeName targetType() {
        var type = getTarget().type();
        checkState(KnownTypes.instance()
                             .contains(type),
                   "Unknown type: `%s`.", type);
        return type;
    }

    /**
     * Obtains target filters specified in the query.
     */
    default TargetFilters filters() {
        return getTarget().getFilters();
    }

    /**
     * Obtains the format for the response to the query.
     */
    default ResponseFormat responseFormat() {
        return getFormat();
    }

    /**
     * Tells if this query requests all instances of the {@linkplain #targetType() target type}.
     */
    default boolean all() {
        return getTarget().getIncludeAll();
    }
}
