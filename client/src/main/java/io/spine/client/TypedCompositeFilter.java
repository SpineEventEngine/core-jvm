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
import com.google.protobuf.Message;
import io.spine.client.CompositeFilter.CompositeOperator;
import io.spine.value.ValueHolder;

import java.io.Serial;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;

import static com.google.common.collect.ImmutableList.toImmutableList;
import static io.spine.client.Filters.composeFilters;
import static io.spine.client.Filters.extractFilters;

/**
 * A typed wrapper around the {@link CompositeFilter} instance.
 *
 * @param <M>
 *         the type of a filtered message
 */
abstract class TypedCompositeFilter<M extends Message>
        extends ValueHolder<CompositeFilter>
        implements CompositeMessageFilter<M> {

    @Serial
    private static final long serialVersionUID = 0L;

    private final ImmutableList<MessageFilter<M>> filters;

    TypedCompositeFilter(CompositeFilter filter, Function<Filter, MessageFilter<M>> wrapper) {
        super(filter);
        this.filters = filter.getFilterList()
                             .stream()
                             .map(wrapper)
                             .collect(toImmutableList());
    }

    TypedCompositeFilter(Collection<? extends TypedFilter<M>> filters,
                         CompositeOperator operator) {
        super(composeFilters(extractFilters(filters), operator));
        this.filters = ImmutableList.copyOf(filters);
    }

    CompositeFilter filter() {
        return value();
    }

    @Override
    public List<MessageFilter<M>> filters() {
        return filters;
    }

    @Override
    public CompositeOperator operator() {
        return filter().operator();
    }
}
