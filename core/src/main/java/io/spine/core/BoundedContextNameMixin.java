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

import io.spine.annotation.GeneratedMixin;
import io.spine.annotation.Internal;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * A generated mixin interface for {@link BoundedContextName}.
 */
@SuppressWarnings("ClassReferencesSubclass")
@GeneratedMixin
interface BoundedContextNameMixin extends BoundedContextNameOrBuilder {

    /**
     * Obtains the name of the Bounded Context.
     */
    default String value() {
        return getValue();
    }

    /**
     * Converts this name into the name of the associated System Bounded Context.
     *
     * <p>A name of a System context is the name of the domain context with the {@code _System}
     * suffix.
     */
    @Internal
    default BoundedContextName toSystem() {
        var value = value() + "_System";
        var result = BoundedContextName.newBuilder()
                .setValue(value)
                .build();
        return result;
    }

    /**
     * Compares the name of the system counterpart of the given context to this name.
     *
     * @param name
     *         the name of another context
     * @return {@code true} if this instance represents the name of the System context of the given
     *         domain context, {@code false} otherwise
     */
    default boolean isSystemOf(BoundedContextName name) {
        checkNotNull(name);
        return name.toSystem()
                   .equals(this);
    }
}
