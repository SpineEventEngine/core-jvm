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

import io.spine.base.EntityState;
import io.spine.client.CompositeFilter.CompositeOperator;

import java.io.Serial;
import java.util.Collection;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.collect.Lists.asList;
import static io.spine.client.CompositeFilter.CompositeOperator.ALL;
import static io.spine.client.CompositeFilter.CompositeOperator.EITHER;

/**
 * A subscription filter that aggregates one or more {@link EntityState} filters.
 */
public final class CompositeEntityStateFilter extends TypedCompositeFilter<EntityState<?>> {

    @Serial
    private static final long serialVersionUID = 0L;

    private CompositeEntityStateFilter(Collection<EntityStateFilter> filters,
                                       CompositeOperator operator) {
        super(filters, operator);
    }

    /**
     * Creates a new conjunction composite filter.
     *
     * <p>A record is considered matching this filter if and only if it matches all of the
     * passed filters.
     */
    public static CompositeEntityStateFilter
    all(EntityStateFilter first, EntityStateFilter... rest) {
        checkNotNull(first);
        checkNotNull(rest);
        return new CompositeEntityStateFilter(asList(first, rest), ALL);
    }

    /**
     * Creates a new disjunction composite filter.
     *
     * <p>A record is considered matching this filter if it matches at least one of the passed
     * filters.
     */
    public static CompositeEntityStateFilter
    either(EntityStateFilter first, EntityStateFilter... rest) {
        checkNotNull(first);
        checkNotNull(rest);
        return new CompositeEntityStateFilter(asList(first, rest), EITHER);
    }

}
