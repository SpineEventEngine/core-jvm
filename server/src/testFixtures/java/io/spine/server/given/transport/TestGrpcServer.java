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

package io.spine.server.given.transport;

import io.grpc.Server;

import java.util.concurrent.TimeUnit;

/**
 * A test implementation of the gRPC server.
 *
 * <p>Does nothing except recording own "up"/"down" state.
 *
 * <p>As this server doesn't acquire any resources, nor does it process any calls, being
 * {@linkplain #isShutdown() shutdown} for it is the same as being
 * {@linkplain #isTerminated() terminated}.
 *
 * <p>For the same reasons all {@code awaitTermination(...)} calls are NO-OP.
 */
public final class TestGrpcServer extends Server {

    private boolean isShutdownAndTerminated;

    @Override
    public Server start() {
        return this;
    }

    @Override
    public Server shutdown() {
        isShutdownAndTerminated = true;
        return this;
    }

    @Override
    public Server shutdownNow() {
        isShutdownAndTerminated = true;
        return this;
    }

    @Override
    public boolean isShutdown() {
        return isShutdownAndTerminated;
    }

    @Override
    public boolean isTerminated() {
        return isShutdownAndTerminated;
    }

    @Override
    public boolean awaitTermination(long timeout, TimeUnit unit) {
        return true;
    }

    @Override
    public void awaitTermination() {
        // NO-OP as it's not necessary to await anything.
    }
}
