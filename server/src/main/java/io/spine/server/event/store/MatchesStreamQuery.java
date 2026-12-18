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

package io.spine.server.event.store;

import io.spine.core.Event;
import io.spine.server.event.EventFilter;
import io.spine.server.event.EventStreamQuery;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Predicate;

import static com.google.common.base.Preconditions.checkNotNull;
import static java.util.Objects.requireNonNull;

/**
 * The predicate for filtering {@code Event} instances by {@link EventStreamQuery}.
 *
 * <p>The predicate ignores the time of bounds and matches only
 * the {@link io.spine.base.FieldFilter fields} of the event message and
 * the {@link io.spine.core.EventContext EventContext}.
 */
final class MatchesStreamQuery implements Predicate<Event> {

    private final List<EventFilter> filterList;

    MatchesStreamQuery(EventStreamQuery query) {
        checkNotNull(query);
        this.filterList = query.getFilterList();
    }

    @Override
    public boolean test(@Nullable Event input) {
        requireNonNull(input);
        if (filterList.isEmpty()) {
            return true; // No filters specified.
        }
        // Check if one of the filters matches. If so, the event matches.
        for (var filter : filterList) {
            Predicate<Event> filterPredicate = new MatchFilter(filter);
            if (filterPredicate.test(input)) {
                return true;
            }
        }
        return false;
    }
}
