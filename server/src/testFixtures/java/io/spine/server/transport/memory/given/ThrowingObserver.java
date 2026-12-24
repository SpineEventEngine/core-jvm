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

package io.spine.server.transport.memory.given;

import io.grpc.stub.StreamObserver;
import io.spine.server.integration.ExternalMessage;

import static io.spine.util.Exceptions.newIllegalStateException;

/**
 * A {@link StreamObserver} that always throws an {@link IllegalStateException} in
 * {@code onNext(...)}.
 */
public final class ThrowingObserver implements StreamObserver<ExternalMessage> {

    private static final String ERROR_MESSAGE = "Ignore this observer error.";

    private boolean onNextCalled = false;

    @Override
    public void onNext(ExternalMessage value) {
        onNextCalled = true;
        throw newIllegalStateException(ERROR_MESSAGE);
    }

    @Override
    public void onError(Throwable t) {
        // NO-OP.
    }

    @Override
    public void onCompleted() {
        // NO-OP.
    }

    public boolean onNextCalled() {
        return onNextCalled;
    }
}
