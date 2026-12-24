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

package io.spine.server.model.given;

import io.spine.base.RejectionMessage;
import io.spine.base.RejectionThrowable;
import io.spine.test.model.Rejections;

import java.io.IOException;

import static io.spine.base.Identifier.newUuid;

/**
 * Provides methods used by {@link io.spine.server.model.MethodExceptionCheckTest}.
 */
@SuppressWarnings("unused") // Reflective access.
public final class StubMethodContainer {

    private static void noExceptions() {
    }

    private static void checkedException() throws Exception {
        throw new IOException("Test checked exception");
    }

    private static void runtimeException() throws RuntimeException {
        throw new RuntimeException("Test runtime exception");
    }

    private static void customException() throws IOException {
        throw new IOException("Test custom exception");
    }

    private static void derivedException() throws DerivedThrowable {
        var rejection = Rejections.ModProjectAlreadyExists.newBuilder()
                .setId(newUuid())
                .build();
        throw new DerivedThrowable(rejection);
    }

    private static final class DerivedThrowable extends RejectionThrowable {

        private static final long serialVersionUID = 0L;

        private DerivedThrowable(RejectionMessage message) {
            super(message);
        }
    }
}
