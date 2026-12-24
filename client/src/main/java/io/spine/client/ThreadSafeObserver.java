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

import javax.annotation.concurrent.ThreadSafe;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * A thread-safe {@code StreamObserver}.
 *
 * <p>Wraps another {@code StreamObserver}, delegating all calls to it in a thread-safe way.
 *
 * @param <V>
 *         the type of the observed values
 */
@ThreadSafe
public final class ThreadSafeObserver<V> implements StreamObserver<V> {

    private final StreamObserver<V> wrapped;

    /**
     * Creates a new instance of {@code ThreadSafeObserver} by wrapping the passed instance
     * and delegating all the calls to it.
     *
     * @param observer
     *         the observer to wrap into a thread-safe shell
     */
    public ThreadSafeObserver(StreamObserver<V> observer) {
        this.wrapped = checkNotNull(observer);
    }

    @Override
    public synchronized void onNext(V value) {
        wrapped.onNext(value);
    }

    @Override
    public synchronized void onError(Throwable t) {
        wrapped.onError(t);
    }

    @Override
    public synchronized void onCompleted() {
        wrapped.onCompleted();
    }
}
