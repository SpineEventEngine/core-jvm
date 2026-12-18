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

import io.grpc.stub.StreamObserver;
import io.spine.base.EntityState;
import io.spine.core.EmptyContext;

/**
 * A collection of entity state consumers that delivers messages to them.
 *
 * @param <S>
 *         the type of entity state messages
 */
final class StateConsumers<S extends EntityState<?>> extends Consumers<S, EmptyContext, S> {

    static <S extends EntityState<?>> Builder<S> newBuilder() {
        return new Builder<>();
    }

    private StateConsumers(Builder<S> builder) {
        super(builder);
    }

    @Override
    StreamObserver<S> toObserver() {
        return new DeliveringStateObserver();
    }

    private final class DeliveringStateObserver extends DeliveringObserver {

        @Override
        S toMessage(S outer) {
            return outer;
        }

        @Override
        EmptyContext toContext(S outer) {
            return EmptyContext.getDefaultInstance();
        }
    }

    static final class Builder<S extends EntityState<?>>
            extends Consumers.Builder<S, EmptyContext, S, Builder<S>> {

        @Override
        Builder<S> self() {
            return this;
        }

        @Override
        public StateConsumers<S> build() {
            return new StateConsumers<>(this);
        }
    }
}
