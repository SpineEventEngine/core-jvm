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

package io.spine.server.transport.memory;

import io.spine.base.Identifier;
import io.spine.logging.WithLogging;
import io.spine.server.integration.ExternalMessage;
import io.spine.server.transport.ChannelId;
import org.jspecify.annotations.Nullable;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;

import static java.lang.String.format;

/**
 * The in-memory subscriber, which uses single-thread delivery of messages.
 *
 * <p>The messages posted by any number of concurrent publishers are delivered to the observers
 * of this subscriber one-by-one in a single thread.
 *
 * <p>This implementation should not be used in production environments, as it is not designed
 * to operate with external transport.
 *
 * @deprecated Only the deprecated {@link SingleThreadInMemTransportFactory} creates
 *         this subscriber.
 */
@Deprecated
final class SingleThreadInMemSubscriber extends InMemorySubscriber implements WithLogging {

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    SingleThreadInMemSubscriber(ChannelId id) {
        super(id);
    }

    @SuppressWarnings("FutureReturnValueIgnored") // Error handling is done manually.
    @Override
    public void onMessage(ExternalMessage message) {
        CompletableFuture.runAsync(() -> callObservers(message), executor)
                         .exceptionally(throwable -> logError(throwable, message));
    }

    /**
     * Conveniently logs an error in {@link CompletableFuture#exceptionally(Function)}.
     *
     * @return {@code null} always
     */
    private @Nullable Void logError(Throwable throwable, ExternalMessage message) {
        logger().atError().withCause(throwable).log(() -> format(
                "Error dispatching an external message `%s` with ID `%s`.",
                message.getOriginalMessage().getTypeUrl(),
                Identifier.unpack(message.getId())));
        return null;
    }

    @Override
    public void close() {
        super.close();
        executor.shutdown();
    }
}
