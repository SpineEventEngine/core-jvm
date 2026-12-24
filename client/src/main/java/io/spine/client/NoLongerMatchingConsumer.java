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

import com.google.protobuf.Any;
import io.spine.base.Identifier;
import io.spine.protobuf.AnyPacker;

import java.util.function.Consumer;

/**
 * Consumer-delegate of entity IDs, which correspond to entities no longer matching
 * the subscription criteria.
 *
 * <p>Unpacks the ID values from the passed {@code Any} instances according
 * to the identifier type passed. It is a responsibility of callees to provide
 * the relevant type of identifiers.
 *
 * @param <I>
 *         the type of entity identifiers
 */
final class NoLongerMatchingConsumer<I> implements Consumer<Any> {

    private final Class<I> idClass;
    private final Consumer<I> delegate;

    /**
     * Creates a new instance of {@code NoLongerMatchingConsumer}.
     *
     * @param idClass
     *         the type of identifiers used to unpack the incoming {@code Any} instances
     * @param delegate
     *         the consumer to delegate the observation to
     */
    NoLongerMatchingConsumer(Class<I> idClass, Consumer<I> delegate) {
        this.idClass = idClass;
        this.delegate = delegate;
    }

    @Override
    public void accept(Any packedId) {
        var entityId = AnyPacker.unpack(packedId, EntityId.class);
        var any = entityId.getId();
        var unpacked = Identifier.unpack(any, idClass);
        delegate.accept(unpacked);
    }
}
