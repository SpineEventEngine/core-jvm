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

package io.spine.server.command;

import com.google.errorprone.annotations.concurrent.LazyInit;
import com.google.protobuf.Any;
import io.spine.base.Error;
import io.spine.core.Event;
import io.spine.core.MessageId;
import io.spine.protobuf.TypeConverter;
import io.spine.server.BoundedContext;
import io.spine.server.ContextAware;
import io.spine.server.Identity;
import io.spine.server.commandbus.CommandDispatcher;
import io.spine.server.event.EventBus;
import io.spine.server.type.SignalEnvelope;
import io.spine.system.server.HandlerFailedUnexpectedly;
import io.spine.system.server.SystemWriteSide;
import io.spine.system.server.event.CommandRejected;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;

import java.util.function.Supplier;

import static io.spine.protobuf.AnyPacker.pack;
import static io.spine.util.Suppliers2.memoize;

/**
 * The abstract base for non-aggregate classes that dispatch commands to their methods
 * and post resulting events to {@link EventBus}.
 */
public abstract class AbstractCommandDispatcher implements CommandDispatcher, ContextAware {

    /** The {@code EventBus} to which the dispatcher posts events it produces. */
    @LazyInit
    private @MonotonicNonNull EventBus eventBus;
    @LazyInit
    private @MonotonicNonNull SystemWriteSide system;

    /** Supplier for a packed version of the dispatcher ID. */
    private final Supplier<Any> producerId;
    private final Supplier<MessageId> eventAnchor;

    {
        producerId = memoize(() -> pack(TypeConverter.toMessage(id())));
        eventAnchor = memoize(() -> Identity.ofProducer(producerId()));
    }

    @Override
    public void registerWith(BoundedContext context) {
        checkNotRegistered();
        eventBus = context.eventBus();
        system = context.systemClient().writeSide();
    }

    @Override
    public boolean isRegistered() {
        return eventBus != null;
    }

    /**
     * Obtains the identity string of the dispatcher.
     *
     * <p>Default implementation returns the fully-qualified name of the class.
     *
     * @return the string with the handler identity
     */
    public String id() {
        return getClass().getName();
    }

    /**
     * Obtains {@linkplain #id() ID} packed into {@code Any} for being used in generated events.
     */
    public Any producerId() {
        return producerId.get();
    }

    /**
     * Posts the passed events to {@link EventBus}.
     */
    protected void postEvents(Iterable<Event> events) {
        checkRegistered();
        eventBus.post(events);
    }

    protected void onError(SignalEnvelope<?, ?, ?> signal, Error error) {
        checkRegistered();
        postHandlerFailedUnexpectedly(signal, error);
    }

    protected void onRejection(SignalEnvelope<?, ?, ?> signal, Event rejection) {
        checkRegistered();
        eventBus.post(rejection);
        postSignalRejected(signal, rejection);
    }

    private void postHandlerFailedUnexpectedly(SignalEnvelope<?, ?, ?> signal, Error error) {
        var systemEvent = HandlerFailedUnexpectedly.newBuilder()
                .setEntity(eventAnchor.get())
                .setHandledSignal(signal.messageId())
                .setError(error)
                .build();
        var origin = signal.asMessageOrigin();
        system.postEvent(systemEvent, origin);
    }

    private void postSignalRejected(SignalEnvelope<?, ?, ?> signal, Event rejection) {
        var commandRejected = CommandRejected.newBuilder()
                .setId(signal.messageId()
                             .asCommandId())
                .setRejectionEvent(rejection)
                .build();
        var origin = rejection.asMessageOrigin();
        system.postEvent(commandRejected, origin);
    }

    /**
     * Indicates whether some other command handler is "equal to" this one.
     *
     * <p>Two command handlers are equal if they handle the same set of commands.
     *
     * @return if the passed {@code CommandHandler} handles the same set of command classes
     * @see #messageClasses()
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof AbstractCommandDispatcher otherHandler)) {
            return false;
        }
        var equals = id().equals(otherHandler.id());
        return equals;
    }

    @Override
    public int hashCode() {
        return id().hashCode();
    }
}
