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
import io.spine.core.EventId;
import io.spine.query.Either;
import io.spine.query.RecordQuery;
import io.spine.query.RecordQueryBuilder;
import io.spine.server.event.EventFilter;
import io.spine.server.event.EventStreamQuery;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.collect.ImmutableList.toImmutableList;
import static io.spine.server.event.store.EventColumn.created;

/**
 * Converts {@link EventStreamQuery} to {@link RecordQuery}.
 */
final class Queries {

    private Queries() {
    }

    /**
     * Converts the {@code EventStreamQuery} to the record query.
     */
    static RecordQuery<EventId, Event> convert(EventStreamQuery query) {
        checkNotNull(query);

        var builder = RecordQuery.newBuilder(EventId.class, Event.class);
        if (!query.includeAll()) {
            addTimeBounds(query, builder);
            addTypeParams(query, builder);
        }
        var result = addOrderAndLimit(query, builder);
        return result;
    }

    @SuppressWarnings("ResultOfMethodCallIgnored")  /* Configuring `builder` step-by-step. */
    private static void addTimeBounds(EventStreamQuery query,
                                      RecordQueryBuilder<EventId, Event> builder) {
        if (query.hasAfter()) {
            var timestamp = query.getAfter();
            builder.where(created).isGreaterThan(timestamp);
        }
        if (query.hasSince()) {
            var timestamp = query.getSince();
            builder.where(created).isGreaterOrEqualTo(timestamp);
        }
        if (query.hasBefore()) {
            var timestamp = query.getBefore();
            builder.where(created).isLessThan(timestamp);
        }
    }

    @SuppressWarnings("ResultOfMethodCallIgnored")  /* Configuring `builder` step-by-step. */
    private static void addTypeParams(EventStreamQuery query,
                                      RecordQueryBuilder<EventId, Event> builder) {
        if (query.getFilterCount() == 0) {
            return;
        }
        var filters = query.getFilterList();
        var eitherStatements = filters.stream()
                .filter(Queries::hasEventType)
                .map(Queries::toEither)
                .collect(toImmutableList());
        builder.either(eitherStatements);
    }

    private static boolean hasEventType(EventFilter f) {
        return !f.getEventType().trim().isEmpty();
    }

    @SuppressWarnings("ResultOfMethodCallIgnored")  /* Configuring `builder` step-by-step. */
    private static Either<RecordQueryBuilder<EventId, Event>> toEither(EventFilter filter) {
        return builder -> {
            var type = filter.getEventType().trim();
            builder.where(EventColumn.type).is(type);
            return builder;
        };
    }

    private static RecordQuery<EventId, Event>
    addOrderAndLimit(EventStreamQuery query, RecordQueryBuilder<EventId, Event> builder) {
        builder.sortAscendingBy(created);
        if (query.hasLimit()) {
            builder.limit(query.getLimit().getValue());
        }

        return builder.build();
    }
}
