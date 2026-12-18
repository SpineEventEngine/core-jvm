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

import com.google.common.collect.ImmutableList;
import com.google.protobuf.Any;
import com.google.protobuf.Message;
import io.spine.annotation.Internal;
import io.spine.base.Identifier;
import io.spine.type.TypeName;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Set;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.base.Identifier.checkSupported;
import static java.util.stream.Collectors.toList;

/**
 * Client-side utilities for working with {@link Query} and
 * {@link Topic Topic} targets.
 */
@Internal
public final class Targets {

    /** Prevents instantiation of this utility class. */
    private Targets() {
    }

    /**
     * Creates a {@link Target} for a subset of events/entities by specifying their IDs.
     *
     * @param targetClass
     *         the class of a target event or entity
     * @param ids
     *         the IDs of interest of type
     *         {@linkplain io.spine.base.Identifier#checkSupported(Class) which is supported as
     *         identifier}
     * @return the instance of {@code Target} assembled according to the parameters.
     * @throws IllegalArgumentException
     *         if any of IDs have invalid type or are {@code null}
     */
    public static Target someOf(Class<? extends Message> targetClass, Set<?> ids) {
        checkNotNull(targetClass);
        checkNotNull(ids);

        var result = composeTarget(targetClass, ids, null);
        return result;
    }

    /**
     * Creates a {@link Target} for all events/entities of the specified type.
     *
     * @param targetClass
     *         the class of a target event/entity
     * @return the instance of {@code Target} assembled according to the parameters.
     */
    public static Target allOf(Class<? extends Message> targetClass) {
        checkNotNull(targetClass);

        var result = composeTarget(targetClass, null, null);
        return result;
    }

    /**
     * Composes a target for the events/entities matching declared predicates.
     *
     * @param targetClass
     *         the class of a target event/entity
     * @param ids
     *         the IDs of interest of type
     *         {@linkplain io.spine.base.Identifier#checkSupported(Class) which is supported as
     *         identifier}
     * @param filters
     *         a set of predicates that target entity state or event message must match
     * @return a {@code Target} instance formed according to the provided parameters
     */
    @SuppressWarnings("CheckReturnValue")
    public static Target composeTarget(Class<? extends Message> targetClass,
                                       @Nullable Iterable<?> ids,
                                       @Nullable Iterable<CompositeFilter> filters) {
        checkNotNull(targetClass);

        var includeAll = (ids == null && filters == null);

        var type = TypeName.of(targetClass);
        var builder = Target.newBuilder()
                .setType(type.value());
        if (includeAll) {
            builder.setIncludeAll(true);
        } else {
            List<?> idsList = nonNullList(ids);
            var idFilter = acceptingOnly(idsList);

            List<CompositeFilter> filterList = nonNullList(filters);
            var targetFilters = targetFilters(filterList, idFilter);
            builder.setFilters(targetFilters);
        }

        return builder.build();
    }

    /**
     * Creates an {@code IdFilter} that accepts only the passed identifiers.
     */
    public static IdFilter acceptingOnly(Collection<?> identifiers) {
        var ids = identifiers
                .stream()
                .distinct()
                .map(Targets::checkId)
                .map(Identifier::pack)
                .collect(toList());
        var filter = idFilter(ids);
        return filter;
    }

    /**
     * Creates an {@code IdFilter} that accepts only the passed identifiers.
     */
    @SafeVarargs
    private static <I> IdFilter toIdFilter(I... id) {
        return acceptingOnly(ImmutableList.copyOf(id));
    }

    private static IdFilter idFilter(List<Any> ids) {
        if (ids.isEmpty()) {
            return IdFilter.getDefaultInstance();
        }
        return IdFilter
                .newBuilder()
                .addAllId(ids)
                .build();
    }

    /**
     * Creates {@code TargetFilters} that accepts only entities with the passed identifiers.
     */
    @SafeVarargs
    public static <I> TargetFilters acceptingOnly(I... id) {
        var idFilter = toIdFilter(id);
        var result = TargetFilters.newBuilder()
                .setIdFilter(idFilter)
                .build();
        return result;
    }

    /**
     * Checks that object is not {@code null} and its type
     * {@linkplain io.spine.base.Identifier#checkSupported(Class) is supported as an identifier}.
     *
     * @param item
     *         an object to check
     * @param <I>
     *         a type of an object to check
     * @return the passed object
     */
    private static <I> I checkId(I item) {
        checkNotNull(item);
        checkSupported(item.getClass());
        return item;
    }

    private static TargetFilters targetFilters(List<CompositeFilter> filters, IdFilter idFilter) {
        return TargetFilters.newBuilder()
                            .setIdFilter(idFilter)
                            .addAllFilter(filters)
                            .build();
    }

    /**
     * Returns an empty list in case of {@code null} input.
     *
     * @return a new {@link List} instance
     */
    private static <T> ImmutableList<T> nonNullList(@Nullable Iterable<T> input) {
        if (input == null) {
            return ImmutableList.of();
        }
        return ImmutableList.copyOf(input);
    }
}
