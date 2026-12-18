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
import com.google.common.testing.NullPointerTester;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;

@DisplayName("`CompositeObserver` should")
class CompositeObserverTest {

    @Test
    @DisplayName("not accept `null` observer list on construction")
    void passNullToleranceCheck() {
        new NullPointerTester()
                .testAllPublicConstructors(CompositeObserver.class);
    }

    @Test
    @DisplayName("delegate `onNext` calls to wrapped observers")
    void delegateOnNext() {
        MemoizingObserver<String> observer1 = StreamObservers.memoizingObserver();
        MemoizingObserver<String> observer2 = StreamObservers.memoizingObserver();
        StreamObserver<String> observer =
                new CompositeObserver<>(ImmutableList.of(observer1, observer2));

        var value = "String value.";
        observer.onNext(value);

        assertThat(observer1.firstResponse()).isEqualTo(value);
        assertThat(observer2.firstResponse()).isEqualTo(value);
    }

    @Test
    @DisplayName("delegate `onError` calls to wrapped observers")
    void delegateOnError() {
        MemoizingObserver<String> observer1 = StreamObservers.memoizingObserver();
        MemoizingObserver<String> observer2 = StreamObservers.memoizingObserver();
        StreamObserver<String> observer =
                new CompositeObserver<>(ImmutableList.of(observer1, observer2));

        var error = new RuntimeException("An error.");
        observer.onError(error);

        assertThat(observer1.getError()).isEqualTo(error);
        assertThat(observer2.getError()).isEqualTo(error);
    }

    @Test
    @DisplayName("delegate `onCompleted` calls to wrapped observers")
    void delegateOnCompleted() {
        MemoizingObserver<String> observer1 = StreamObservers.memoizingObserver();
        MemoizingObserver<String> observer2 = StreamObservers.memoizingObserver();
        StreamObserver<String> observer =
                new CompositeObserver<>(ImmutableList.of(observer1, observer2));

        observer.onCompleted();

        assertThat(observer1.isCompleted()).isTrue();
        assertThat(observer2.isCompleted()).isTrue();
    }
}
