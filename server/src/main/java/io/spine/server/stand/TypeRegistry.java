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
import io.spine.server.Closeable;
import io.spine.server.entity.Entity;
import io.spine.server.entity.QueryableRepository;
import io.spine.server.entity.Repository;
import io.spine.type.TypeName;

import java.util.Optional;

/**
 * The registry of all {@linkplain TypeName types} managed by an instance of {@linkplain Stand}.
 *
 * <p>In addition to types, manages the information about the {@linkplain Repository repositories}
 * for the objects of known types.
 */
interface TypeRegistry extends Closeable {

    /**
     * Registers a {@linkplain Repository repository} of objects and
     * {@linkplain Repository#entityStateType its entity state type} in this registry.
     *
     * <p>For {@linkplain QueryableRepository queryable repositories},
     * the reference to the {@code repository} is also kept to allow accessing its records
     * from {@code Stand}.
     *
     * <p>An {@link io.spine.server.aggregate.AggregateRepository AggregateRepository} is
     * queryable as well, so its reference is kept as described above. In addition, its
     * entity state type is remembered among the {@linkplain #aggregateTypes() aggregate types}.
     */
    <I, E extends Entity<I, ?>> void register(Repository<I, E> repository);

    /**
     * Obtains the instance of {@linkplain QueryableRepository repository} for the passed
     * {@linkplain TypeName type}, if it {@linkplain #register(Repository) has been registered}
     * previously.
     *
     * @param type
     *         the type of {@code Entity} to obtain a repository for
     * @return {@code QueryableRepository} managing the objects of the given {@code type},
     *         or {@code Optional.empty()} if no such repository has been registered
     */
    Optional<QueryableRepository<?, ?>> recordRepositoryOf(TypeName type);

    /**
     * Reads all {@link io.spine.server.aggregate.Aggregate Aggregate} entity state types
     * registered in this instance of registry.
     *
     * @return the names of the types
     */
    ImmutableSet<TypeName> aggregateTypes();

    /**
     * Reads all entity types, whose repositories are registered in this instance of registry.
     *
     * <p>The result includes all values from {@link #aggregateTypes()} as well.
     *
     * @return the names of the types
     */
    ImmutableSet<TypeName> allTypes();
}
