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

package io.spine.server.stand;

import com.google.common.collect.ImmutableSet;
import io.spine.server.aggregate.AggregateRepository;
import io.spine.server.entity.Entity;
import io.spine.server.entity.QueryableRepository;
import io.spine.server.entity.Repository;
import io.spine.type.TypeName;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import static java.util.Collections.synchronizedSet;
import static java.util.Optional.ofNullable;

/**
 * The in-memory concurrency-friendly implementation of
 * {@linkplain TypeRegistry Stand type registry}.
 */
final class InMemoryTypeRegistry implements TypeRegistry {

    /**
     * The mapping between the names of entity state types and the repositories providing
     * the entities of these types.
     */
    private final ConcurrentMap<TypeName, QueryableRepository<?, ?>> repositories =
            new ConcurrentHashMap<>();

    private final Set<TypeName> aggregateTypes = synchronizedSet(new HashSet<>());

    /** Prevents instantiation from the outside. */
    private InMemoryTypeRegistry() {
    }

    static TypeRegistry newInstance() {
        return new InMemoryTypeRegistry();
    }

    @Override
    @SuppressWarnings("ChainOfInstanceofChecks")
    public <I, E extends Entity<I, ?>> void register(Repository<I, E> repository) {
        var entityType = repository.entityStateType();

        if (repository instanceof QueryableRepository) {
            @SuppressWarnings("unchecked")  /* Guaranteed by the `QueryableRepository` contract. */
            var recordRepo = (QueryableRepository<I, ?>) repository;
            repositories.put(entityType, recordRepo);
        }
        if (repository instanceof AggregateRepository) {
            aggregateTypes.add(entityType);
        }
    }

    @Override
    public Optional<QueryableRepository<?, ?>> recordRepositoryOf(TypeName type) {
        var repo = repositories.get(type);
        Optional<QueryableRepository<?, ?>> result = ofNullable(repo);
        return result;
    }

    @Override
    public ImmutableSet<TypeName> aggregateTypes() {
        var result = ImmutableSet.copyOf(aggregateTypes);
        return result;
    }

    @Override
    public ImmutableSet<TypeName> allTypes() {
        return ImmutableSet.copyOf(repositories.keySet());
    }

    @Override
    public boolean isOpen() {
        return !repositories.isEmpty();
    }

    @Override
    public void close() {
        repositories.clear();
    }
}
