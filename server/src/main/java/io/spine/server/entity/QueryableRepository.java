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

package io.spine.server.entity;

import io.spine.annotation.Internal;
import io.spine.base.EntityState;
import io.spine.client.ResponseFormat;
import io.spine.client.TargetFilters;
import io.spine.query.EntityQuery;

import java.util.Iterator;

import static io.spine.protobuf.AnyPacker.unpack;

/**
 * A repository that may be queried for {@linkplain EntityRecord entity records}
 * or states of stored entities.
 *
 * @param <I>
 *         the type of identifiers of stored entities
 * @param <S>
 *         the type of stored entity states
 */
@Internal
public interface QueryableRepository<I, S extends EntityState<I>> {

    /**
     * Queries this repository for the records according to the specified filters and returns
     * the response in the format of choice.
     *
     * @param filters
     *         filters to apply to the records when querying
     * @param format
     *         the format of the response
     * @return an iterator over the results
     */
    Iterator<EntityRecord> findRecords(TargetFilters filters, ResponseFormat format);

    /**
     * Queries this repository for the records and returns them according to the specified format.
     *
     * @param format
     *         the format of the response
     * @return an iterator over the results
     */
    Iterator<EntityRecord> findRecords(ResponseFormat format);

    /**
     * Queries this repository for the states of stored entities.
     *
     * @param query
     *         the query to execute
     * @return an iterator over the results
     */
    Iterator<S> findStates(EntityQuery<I, S, ?> query);

    /**
     * Unpacks the {@code Entity} state stored in the provided {@link EntityRecord} into
     * a message of type {@code S}.
     *
     * <p>It is the responsibility of a caller to submit the {@code EntityRecord}s that
     * store the states of a compatible type.
     *
     * @param record
     *         record storing the packed state of type {@code S}
     * @return unpacked {@code Entity} state
     */
    @SuppressWarnings("unchecked")  /* Ensured by the repository contract. */
    default S stateFrom(EntityRecord record) {
        return (S) unpack(record.getState());
    }
}
