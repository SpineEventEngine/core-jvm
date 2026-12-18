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

package io.spine.server.event;

import com.google.protobuf.Message;

/**
 * An interface for the generated {@link EventStreamQuery} type.
 */
interface EventStreamQueryMixin extends Message, EventStreamQueryOrBuilder {

    /**
     * Checks if the query should retrieve all the events in the store.
     *
     * <p>If the query specifies no filters, no time bounds and no limit,
     * it is aimed for all the events.
     *
     * @return {@code true} if this is a default instance, {@code false} otherwise
     */
    @SuppressWarnings("OverlyComplexBooleanExpression")
    default boolean includeAll() {
        return getFilterCount() == 0
                && !hasBefore()
                && !hasAfter()
                && !hasSince()
                && !hasLimit();
    }
}
