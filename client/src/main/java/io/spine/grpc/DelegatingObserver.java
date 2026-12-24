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

import io.grpc.stub.StreamObserver;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * A stream observer that delegates calls to another observer of the same target type.
 *
 * <p>This class is meant to be used as an implementation base for observers that delegate all or
 * some calls to a given observer. The implementations may discard calls to {@code super} when not
 * required.
 *
 * @param <T>
 *         the observed type
 */
public abstract class DelegatingObserver<T> implements StreamObserver<T> {

    private final StreamObserver<? super T> delegate;

    protected DelegatingObserver(StreamObserver<? super T> delegate) {
        this.delegate = checkNotNull(delegate);
    }

    @Override
    public void onNext(T value) {
        delegate.onNext(value);
    }

    @Override
    public void onError(Throwable t) {
        delegate.onError(t);
    }

    @Override
    public void onCompleted() {
        delegate.onCompleted();
    }
}
