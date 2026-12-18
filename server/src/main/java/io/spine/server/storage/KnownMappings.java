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

package io.spine.server.storage;

import com.google.common.cache.CacheBuilder;
import com.google.common.cache.CacheLoader;
import com.google.common.cache.LoadingCache;

import java.util.Optional;
import java.util.function.Function;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Speeds up the discovery of the {@link ColumnMapping} by the type of column.
 *
 * <p>Searches for the column mappings among user-provided custom mappings.
 * If nothing is found for the given column type, the standard mappings are searched.
 *
 * <p>In real-life scenarios, the search for the column mapping corresponding
 * to the column type is performed many times for the same inputs. As long as the mappings
 * are configured during the application setup, it makes sense to cache
 * the mapping values per column type.
 *
 * @param <R>
 *         type of the column to persist the column value as
 */
final class KnownMappings<R> {

    private final FindMapping<R> findStandardMapping;
    private final FindMapping<R> findCustomMapping;

    /**
     * Cached column mappings per type.
     *
     * <p>Without caching, this operation may be executed for too many times
     * for the same input.
     */
    private final LoadingCache<Class<?>, Optional<ColumnTypeMapping<?, ? extends R>>>
            mappingsByType = CacheBuilder.newBuilder()
            .maximumSize(300)
            .build(new CacheLoader<>() {
                @Override
                public Optional<ColumnTypeMapping<?, ? extends R>> load(Class<?> type) {
                    var result = findCustomMapping.apply(type);
                    if (result.isEmpty()) {
                        result = findStandardMapping.apply(type);
                    }
                    return result;
                }
            });

    /**
     * Creates a new instance.
     *
     * @param findStandardMapping
     *         function searching for the mapping in standard column mappings
     * @param findCustomMapping
     *         function searching for the mapping among custom mappings
     */
    KnownMappings(FindMapping<R> findStandardMapping, FindMapping<R> findCustomMapping) {
        this.findStandardMapping = checkNotNull(findStandardMapping);
        this.findCustomMapping = checkNotNull(findCustomMapping);
    }

    /**
     * Obtains the type mapping for the given value and returns it as {@code Optional}.
     *
     * <p>Returns {@code Optional.empty()} if no mapping has been found.
     *
     * @param type
     *         type to look the mapping up for
     * @apiNote The returning type is {@code Optional}, as soon as the callee would have
     *         some logic on handling the {@code Optional.empty()} results
     *         in a pseudo-functional way. Returning {@code null} instead would break
     *         the functional nature of the calling code.
     */
    Optional<ColumnTypeMapping<?, ? extends R>> get(Class<?> type) {
        return mappingsByType.getUnchecked(type);
    }

    /**
     * Obtains the mapping for the given column type.
     *
     * @param <R>
     *         type of the column to persist the column value as
     */
    @FunctionalInterface
    interface FindMapping<R>
            extends Function<Class<?>, Optional<ColumnTypeMapping<?, ? extends R>>> {
    }
}
