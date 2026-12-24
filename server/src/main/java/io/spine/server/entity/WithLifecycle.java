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

package io.spine.server.entity;

/**
 * Something with {@link LifecycleFlags}.
 */
public interface WithLifecycle {

    /**
     * Obtains current lifecycle flags.
     *
     * @apiNote This method is provided for mixing in with the generated code.
     * @see #lifecycleFlags()
     */
    @SuppressWarnings("override") // not marked in the generated code
    LifecycleFlags getLifecycleFlags();

    /**
     * Obtains current lifecycle flags.
     */
    default LifecycleFlags lifecycleFlags() {
        return getLifecycleFlags();
    }

    /**
     * Shows if current instance is marked as archived or not.
     */
    default boolean isArchived() {
        return lifecycleFlags().getArchived();
    }

    /**
     * Shows if current instance is marked as deleted or not.
     */
    default boolean isDeleted() {
        return lifecycleFlags().getDeleted();
    }

    /**
     * Verifies if any of the lifecycle attributes is set.
     *
     * @return {@code false} if any of the attributes is set, {@code true} otherwise
     */
    default boolean isActive() {
        return !(isArchived() || isDeleted());
    }
}
