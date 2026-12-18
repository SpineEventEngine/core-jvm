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
import com.google.common.testing.NullPointerTester;
import com.google.protobuf.Timestamp;
import io.grpc.stub.StreamObserver;
import io.spine.base.Time;
import io.spine.grpc.MemoizingObserver;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.stream.IntStream;

import static com.google.common.collect.ImmutableList.toImmutableList;
import static com.google.common.testing.NullPointerTester.Visibility.PUBLIC;
import static com.google.common.truth.Truth.assertThat;

@DisplayName("`ThreadSafeObserver` should")
class ThreadSafeObserverTest {

    @Test
    @DisplayName("not accept `null`s in its ctor")
    void notAcceptNullsInCtor() {
        new NullPointerTester().testConstructors(ThreadSafeObserver.class, PUBLIC);
    }

    @Test
    @DisplayName("delegate all calls to a wrapped `StreamObserver` instance")
    void delegate() {
        var original = new MemoizingObserver<Timestamp>();
        StreamObserver<Timestamp> threadSafe = new ThreadSafeObserver<>(original);

        assertThat(original.isCompleted()).isFalse();
        threadSafe.onCompleted();
        assertThat(original.isCompleted()).isTrue();

        assertThat(original.getError()).isNull();
        Exception exception = exception();
        threadSafe.onError(exception);
        assertThat(original.getError()).isEqualTo(exception);

        assertThat(original.responses()).isEmpty();
        var values = timestamps();
        values.forEach(threadSafe::onNext);
        assertThat(original.responses()).containsExactlyElementsIn(values);
    }

    private static ImmutableList<Timestamp> timestamps() {
        var values =
                IntStream.range(0, 10)
                         .mapToObj(i -> Time.currentTime())
                         .collect(toImmutableList());
        return values;
    }

    private static NullPointerException exception() {
        var exception = new NullPointerException("This is a test NPE.");
        return exception;
    }
}
