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
import io.spine.annotation.GeneratedMixin;
import io.spine.base.EntityState;
import io.spine.core.Version;
import io.spine.protobuf.AnyPacker;
import io.spine.type.UnexpectedTypeException;

import java.util.List;

import static com.google.common.collect.ImmutableList.toImmutableList;
import static io.spine.protobuf.AnyPacker.unpack;
import static io.spine.protobuf.AnyPacker.unpackFunc;

/**
 * Extends {@link QueryResponse} with useful methods.
 */
@GeneratedMixin
interface QueryResponseMixin extends QueryResponseOrBuilder {

    /**
     * Obtains the size of the response.
     */
    default int size() {
        var result = getMessageList().size();
        return result;
    }

    /**
     * Verifies if the response is empty.
     */
    default boolean isEmpty() {
        var result = size() == 0;
        return result;
    }

    /**
     * Obtains immutable list of entity states returned in this query response.
     */
    default ImmutableList<? extends EntityState<?>> states() {
        ImmutableList<EntityState<?>> result = getMessageList()
                .stream()
                .map(EntityStateWithVersion::getState)
                .map(AnyPacker::unpack)
                .map((m) -> (EntityState<?>) m)
                .collect(toImmutableList());
        return result;
    }

    /**
     * Obtains immutable list of the queried entity states of the given type.
     *
     * @throws UnexpectedTypeException if the {@code type} does not match the actual result type
     */
    default <S extends EntityState<?>> ImmutableList<S> states(Class<S> type)
            throws UnexpectedTypeException {
        var result = getMessageList()
                .stream()
                .map(EntityStateWithVersion::getState)
                .map(unpackFunc(type))
                .collect(toImmutableList());
        return result;
    }

    /**
     * Obtains entity state at the given index.
     *
     * @throws IndexOutOfBoundsException
     *         if the index is out of the range of entities returned by this query response
     */
    default EntityState<?> state(int index) {
        var stateWithVersion = getMessageList().get(index);
        var result = (EntityState<?>) unpack(stateWithVersion.getState());
        return result;
    }

    /**
     * Obtains immutable list of entity states returned in this query response.
     */
    default List<Version> versions() {
        var result = getMessageList().stream()
                .map(EntityStateWithVersion::getVersion)
                .collect(toImmutableList());
        return result;
    }

    /**
     * Obtains the version of the entity at the given index.
     *
     * @throws IndexOutOfBoundsException
     *         if the index is out of the range of entities returned by this query response
     */
    default Version version(int index) {
        var stateWithVersion = getMessageList().get(index);
        var result = stateWithVersion.getVersion();
        return result;
    }
}
