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

import com.google.protobuf.Any;
import com.google.protobuf.Message;
import io.spine.base.Field;
import io.spine.base.FieldFilter;
import io.spine.core.Event;
import io.spine.core.EventContext;
import io.spine.server.event.EventFilter;
import io.spine.server.type.PackedMessages;
import io.spine.type.TypeName;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;

import static io.spine.protobuf.AnyPacker.unpackFunc;
import static io.spine.server.type.PackedMessages.withStandardPrefix;
import static io.spine.util.Exceptions.newIllegalArgumentException;
import static java.util.stream.Collectors.toList;

/**
 * The predicate for filtering events by {@link EventFilter}.
 */
final class MatchFilter implements Predicate<Event> {

    /**
     * The name of the type of events to accept.
     *
     * <p>If null, all events are accepted.
     */
    private final @Nullable TypeName eventType;

    /**
     * The list of aggregate IDs of which events to accept, with the standard type URL prefix.
     *
     * <p>If null, all IDs are accepted.
     */
    private final @Nullable List<Any> aggregateIds;

    private final Collection<FieldFilter> eventFieldFilters;
    private final Collection<FieldFilter> contextFieldFilters;

    MatchFilter(EventFilter filter) {
        this.eventType = getEventType(filter);
        this.aggregateIds = getAggregateIdentifiers(filter);
        this.eventFieldFilters = filter.getEventFieldFilterList();
        this.contextFieldFilters = filter.getContextFieldFilterList();
    }

    private static @Nullable TypeName getEventType(EventFilter filter) {
        var eventType = filter.getEventType().trim();
        var result = eventType.isEmpty()
                     ? null
                     : TypeName.of(eventType);
        return result;
    }

    private static @Nullable List<Any> getAggregateIdentifiers(EventFilter filter) {
        var aggregateIdList = filter.getAggregateIdList();
        var result = aggregateIdList.isEmpty()
                     ? null
                     : aggregateIdList.stream()
                                      .map(PackedMessages::withStandardPrefix)
                                      .toList();
        return result;
    }

    @Override
    public boolean test(@Nullable Event event) {
        if (event == null) {
            return false;
        }

        if (!checkEventType(event)) {
            return false;
        }

        var eventMessage = event.enclosedMessage();
        var context = event.context();

        if (!checkAggregateIds(context)) {
            return false;
        }

        if (!check(eventMessage, eventFieldFilters)) {
            return false;
        }

        var result = check(context, contextFieldFilters);
        return result;
    }

    private boolean checkAggregateIds(EventContext context) {
        if (aggregateIds == null) {
            return true;
        }
        var aggregateId = withStandardPrefix(context.getProducerId());
        var result = aggregateIds.contains(aggregateId);
        return result;
    }

    private boolean checkEventType(Event event) {
        var result = (eventType == null)
                || eventType.equals(TypeName.ofEnclosed(event.getMessage()));
        return result;
    }

    /**
     * Tells if the passed message matches the filters.
     */
    private static boolean check(Message message, Collection<FieldFilter> filters) {
        for (var filter : filters) {
            var matchesFilter = checkFields(message, filter);
            if (!matchesFilter) {
                return false;
            }
        }
        return true;
    }

    private static boolean checkFields(Message object, FieldFilter filter) {
        var field = fieldFrom(filter);
        var value = field.findValue(object);
        if (value.isEmpty()) {
            /* If there is no value in the field, return `true`
               when the list of required values is also empty. */
            var nothingIsExpected = filter.getValueList().isEmpty();
            return nothingIsExpected;
        }
        var expectedValues = filter.getValueList()
                .stream()
                .map(unpackFunc())
                .collect(toList());
        var msg = (Message) value.get();
        var result = expectedValues.contains(msg);
        return result;
    }

    /**
     * Obtains the last component from a potentially fully-qualified field path
     * from the passed filter.
     */
    private static Field fieldFrom(FieldFilter filter) {
        var path = filter.getFieldPath();
        var fieldName = path.substring(path.lastIndexOf('.') + 1);
        if (fieldName.isEmpty()) {
            throw newIllegalArgumentException(
                    "Unable to get a field name from the field filter: `%s`.", filter);
        }
        return Field.named(fieldName);
    }
}
