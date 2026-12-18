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

package io.spine.grpc;

import com.google.common.collect.ImmutableList;
import io.grpc.stub.StreamObserver;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * A stream observer that delegates calls to multiple other observers with the same target type.
 *
 * <p>The observers are called in the exact same order in which they are specified on object
 * construction.
 *
 * @param <T>
 *         the observed type
 */
public final class CompositeObserver<T> implements StreamObserver<T> {

    private final ImmutableList<StreamObserver<? super T>> observers;

    public CompositeObserver(Iterable<StreamObserver<? super T>> observers) {
        checkNotNull(observers);
        this.observers = ImmutableList.copyOf(observers);
    }

    @Override
    public void onNext(T value) {
        observers.forEach(o -> o.onNext(value));
    }

    @Override
    public void onError(Throwable t) {
        observers.forEach(o -> o.onError(t));
    }

    @Override
    public void onCompleted() {
        observers.forEach(StreamObserver::onCompleted);
    }
}
