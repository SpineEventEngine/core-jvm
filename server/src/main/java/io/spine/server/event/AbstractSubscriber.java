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

package io.spine.server.event;

import com.google.common.collect.ImmutableSet;
import com.google.errorprone.annotations.concurrent.LazyInit;
import io.spine.base.Error;
import io.spine.core.BoundedContextName;
import io.spine.core.MessageId;
import io.spine.core.Subscribe;
import io.spine.logging.WithLogging;
import io.spine.server.BoundedContext;
import io.spine.server.ContextAware;
import io.spine.server.Identity;
import io.spine.server.bus.MessageDispatcher;
import io.spine.server.dispatch.DispatchOutcome;
import io.spine.server.dispatch.DispatchOutcomeHandler;
import io.spine.server.entity.model.StateClass;
import io.spine.server.event.model.EventSubscriberClass;
import io.spine.server.model.Receptors;
import io.spine.server.type.EventClass;
import io.spine.server.type.EventEnvelope;
import io.spine.system.server.HandlerFailedUnexpectedly;
import io.spine.system.server.NoOpSystemWriteSide;
import io.spine.system.server.SystemWriteSide;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;

import java.util.function.Supplier;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.server.dispatch.DispatchOutcomes.ignored;
import static io.spine.server.event.model.EventSubscriberClass.asEventSubscriberClass;
import static io.spine.server.tenant.TenantAwareRunner.with;
import static io.spine.util.Suppliers2.memoize;
import static java.lang.String.format;

/**
 * The abstract base for objects that subscribe to events and to the updates of entity states.
 *
 * <p>An event subscriber method takes an event, and a state subscriber method takes
 * an entity state; see {@link io.spine.core.Subscribe}. Instances receive the events from
 * {@link EventBus}.
 *
 * <p>Objects may also receive events via {@link EventDispatcher}s that can be
 * registered with {@code EventBus}.
 *
 * @see EventBus#register(MessageDispatcher)
 * @see io.spine.core.Subscribe
 */
@Receptors(Subscribe.class)
public abstract class AbstractSubscriber
        implements EventDispatcher, StateUpdateDispatcher, EventSubscriber, ContextAware,
                   WithLogging {

    /** Model class for this subscriber. */
    private final EventSubscriberClass<?> thisClass = asEventSubscriberClass(getClass());
    private final Supplier<MessageId> eventAnchor = memoize(
            () -> Identity.ofSingleton(getClass()));
    @LazyInit
    private SystemWriteSide system = NoOpSystemWriteSide.INSTANCE;
    @LazyInit
    private @MonotonicNonNull BoundedContextName contextName;

    @Override
    public void registerWith(BoundedContext context) {
        checkNotNull(context);
        checkNotRegistered();
        contextName = context.name();
        system = context.systemClient()
                        .writeSide();
    }

    @Override
    public boolean isRegistered() {
        return contextName != null;
    }

    /**
     * Dispatches the event to the handling method.
     *
     * @param event
     *         the envelope with the event
     */
    @Override
    public final DispatchOutcome dispatch(EventEnvelope event) {
        return with(event.tenantId()).evaluate(() -> handle(event));
    }

    /**
     * Handles an event dispatched to this subscriber instance.
     *
     * <p>By default, passes the event to the corresponding
     * {@linkplain io.spine.core.Subscribe subscriber} method of the entity.
     */
    protected DispatchOutcome handle(EventEnvelope event) {
        var outcome =
                thisClass.subscriberOf(event)
                         .map(method -> method.invoke(this, event))
                         .orElseGet(() -> ignored(thisClass, event));
        DispatchOutcomeHandler.from(outcome)
                .onError(e -> postFailure(e, event))
                .onIgnored(i -> logOnIgnored(event))
                .handle();
        return outcome;
    }

    private void postFailure(Error error, EventEnvelope event) {
        var systemEvent = HandlerFailedUnexpectedly.newBuilder()
                .setEntity(eventAnchor())
                .setHandledSignal(event.messageId())
                .setError(error)
                .build();
        system.postEvent(systemEvent, event.asMessageOrigin());
    }

    private void logOnIgnored(EventEnvelope event) {
        if (!event.isEntityStateUpdate()) {
            logger().atDebug().log(() -> format(
                    "Subscriber `%s` filtered out and ignored event %s[ID: %s].",
                    thisClass, event.messageClass(), event.id().value()));
        }
    }

    private MessageId eventAnchor() {
        return eventAnchor.get();
    }

    @Override
    public boolean canDispatch(EventEnvelope event) {
        var subscriber = thisClass.subscriberOf(event);
        return subscriber.isPresent();
    }

    @Override
    public ImmutableSet<EventClass> messageClasses() {
        return thisClass.events();
    }

    @Override
    public ImmutableSet<StateClass<?>> stateClasses() {
        return thisClass.states();
    }
}
