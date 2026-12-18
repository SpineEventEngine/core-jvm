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

package io.spine.server.integration;

import com.google.protobuf.Message;
import io.grpc.stub.StreamObserver;
import io.spine.annotation.SPI;
import io.spine.core.BoundedContextName;
import io.spine.logging.WithLogging;
import io.spine.server.transport.Subscriber;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;
import static io.spine.type.Classes.sourceName;
import static io.spine.util.Exceptions.newIllegalStateException;
import static java.lang.String.format;

/**
 * Base routines for the {@linkplain Subscriber#addObserver(StreamObserver) subscriber observers}.
 */
@SPI
public abstract class AbstractChannelObserver
        implements StreamObserver<ExternalMessage>, WithLogging {

    private final BoundedContextName boundedContextName;
    private final Class<? extends Message> messageClass;
    private final AtomicBoolean completed = new AtomicBoolean(false);

    /**
     * Creates a new instance of the observer.
     *
     * @param context
     *         the name of the Bounded Context in which the created observer exists
     * @param messageClass
     *         the type of the observed messages, which are transferred wrapped
     *         into {@code ExternalMessage}
     */
    protected AbstractChannelObserver(BoundedContextName context,
                                      Class<? extends Message> messageClass) {
        this.boundedContextName = context;
        this.messageClass = messageClass;
    }

    /**
     * Handles the {@linkplain ExternalMessage message} received via this channel.
     *
     * <p>This behaviour is specific to the particular channel observer implementation.
     *
     * @param message
     *         the received message
     */
    protected abstract void handle(ExternalMessage message);

    @Override
    public void onError(Throwable t) {
        var wasCompleted = !completed.compareAndSet(false, true);
        if (wasCompleted) {
            logger().atWarning().log(() -> format(
                    "Observer for `%s` received an error despite being closed.",
                    sourceName(messageClass)));
        }
        throw newIllegalStateException("Error caught when observing the incoming " +
                                               "messages of the type `%s`.",
                                       sourceName(messageClass));
    }

    @Override
    public void onCompleted() {
        var wasNotCompleted = completed.compareAndSet(false, true);
        checkState(wasNotCompleted,
                   "Observer of `%s` is already closed.", sourceName(messageClass));
    }

    @Override
    public final void onNext(ExternalMessage message) {
        checkNotNull(message);
        var messageClass = sourceName(message.getClass());
        var originalMessage = message.getOriginalMessage().getTypeUrl();
        checkState(!completed.get(),
                   "Channel `%s` received message (%s[%s]) despite being closed.",
                   this,
                   messageClass,
                   originalMessage);
        var source = message.getBoundedContextName();
        var sameContext = boundedContextName.equals(source)
                || boundedContextName.isSystemOf(source)
                || source.isSystemOf(boundedContextName);
        if (!sameContext) {
            handle(message);
        }
    }

    /**
     * Returns the name of the Bounded Context in scope of which this observer exists.
     */
    protected final BoundedContextName contextName() {
        return boundedContextName;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof AbstractChannelObserver that)) {
            return false;
        }
        return Objects.equals(boundedContextName, that.boundedContextName) &&
                Objects.equals(messageClass, that.messageClass);
    }

    @Override
    public int hashCode() {
        return Objects.hash(boundedContextName, messageClass);
    }
}
