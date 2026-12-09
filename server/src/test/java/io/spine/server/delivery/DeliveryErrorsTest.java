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

package io.spine.server.delivery;

import com.google.common.testing.NullPointerTester;
import io.spine.server.model.ModelError;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.testing.NullPointerTester.Visibility.PACKAGE;
import static com.google.common.truth.Truth.assertThat;
import static io.spine.testing.DisplayNames.NOT_ACCEPT_NULLS;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("`DeliveryErrors` should")
class DeliveryErrorsTest {

    @Test
    @DisplayName(NOT_ACCEPT_NULLS)
    void nulls() {
        var builder = DeliveryErrors.newBuilder();
        new NullPointerTester()
                .testInstanceMethods(builder, PACKAGE);
    }

    @Test
    @DisplayName("accept model errors")
    void acceptErrors() {
        var builder = DeliveryErrors.newBuilder();
        var mockError = new ModelError("boo!");
        builder.add(mockError);
        var errors = builder.build();

        var error = assertThrows(ModelError.class, errors::throwIfAny);
        assertThat(error)
                .isEqualTo(mockError);
    }

    @Test
    @DisplayName("accept runtime exceptions")
    void acceptExceptions() {
        var builder = DeliveryErrors.newBuilder();
        RuntimeException mockException = new IllegalArgumentException("42");
        builder.add(mockException);
        var errors = builder.build();

        var exception = assertThrows(IllegalArgumentException.class,
                                     errors::throwIfAny);
        assertThat(exception)
                .isEqualTo(mockException);
    }

    @Test
    @DisplayName("throw exceptions with suppressed throwables")
    void throwWithSuppressed() {
        var builder = DeliveryErrors.newBuilder();
        var mockError = new ModelError("model is wrong");
        var anotherMockError = new ModelError("completely");
        RuntimeException mockException = new IllegalArgumentException("3.14");
        builder.add(mockError);
        builder.add(anotherMockError);
        builder.add(mockException);

        var errors = builder.build();
        var error = assertThrows(ModelError.class, errors::throwIfAny);
        assertThat(error)
                .isEqualTo(mockError);
        assertThat(error.getSuppressed())
                .asList()
                .containsExactly(anotherMockError, mockException);
    }
}
