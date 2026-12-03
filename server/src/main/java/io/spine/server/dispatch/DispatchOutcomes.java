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

package io.spine.server.dispatch;

import io.spine.base.Identifier;
import io.spine.core.MessageId;
import io.spine.core.Where;
import io.spine.server.model.ModelClass;
import io.spine.server.type.CommandEnvelope;
import io.spine.server.type.EventEnvelope;
import io.spine.server.type.SignalEnvelope;

import java.util.Optional;
import java.util.Set;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.util.Preconditions2.checkNotEmptyOrBlank;
import static java.lang.String.format;

/**
 * A utility for working with {@link DispatchOutcome} instances.
 */
public final class DispatchOutcomes {

    /**
     * Prevents this utility from instantiation.
     */
    private DispatchOutcomes() {
    }

    /**
     * Returns an outcome, which tells about a successful dispatching of the message
     * with the passed ID.
     *
     * @param messageId
     *         identifier of the message
     */
    public static DispatchOutcome successfulOutcome(MessageId messageId) {
        checkNotNull(messageId);
        return withMessageId(messageId)
                .setSuccess(Success.getDefaultInstance())
                .build();
    }

    private static DispatchOutcome.Builder withMessageId(MessageId messageId) {
        return DispatchOutcome
                .newBuilder()
                .setPropagatedSignal(messageId);
    }

    /**
     * Returns an outcome, which tells about a successful dispatching
     * of the passed event envelope.
     *
     * @param event
     *         envelope of the event that was successfully dispatched
     */
    public static DispatchOutcome successfulOutcome(EventEnvelope event) {
        checkNotNull(event);
        return successfulOutcome(event.messageId());
    }

    /**
     * Returns an outcome that tells about a successful dispatching
     * of the passed command envelope.
     *
     * @param command
     *         envelope of the command that was successfully dispatched
     */
    public static DispatchOutcome successfulOutcome(CommandEnvelope command) {
        checkNotNull(command);
        return successfulOutcome(command.messageId());
    }

    /**
     * Returns an outcome, which tells that the passed signal
     * was sent to the inbox of the entity with the passed ID.
     *
     * @param signal
     *         the signal that has been sent to the inbox
     * @param entityId
     *         identifier of the entity, to whose inbox the signal
     *         has been sent
     */
    public static <I> DispatchOutcome sentToInbox(SignalEnvelope<?, ?, ?> signal, I entityId) {
        checkNotNull(signal);
        checkNotNull(entityId);

        var addresses = inboxAddressOf(entityId);
        var outcome = withMessageId(signal.messageId())
                .setSentToInbox(addresses)
                .build();
        return outcome;
    }

    /**
     * Returns an outcome, which tells that the passed signal
     * was intended to be sent to the inbox of the entity with the passed ID.
     *
     * <p>If the passed {@code Optional} of entity ID is not present,
     * returns an outcome telling there were
     * {@linkplain #noTargetsToRoute(SignalEnvelope) no targets} to route the signal to.
     *
     * @param signal
     *         the signal that has been sent to the inbox
     * @param entityId
     *         an optional identifier of the entity, to whose inbox the signal
     *         should have been sent
     */
    @SuppressWarnings("OptionalUsedAsFieldOrParameterType" /* Handling `Optional` uniformly. */)
    public static <I>
    DispatchOutcome maybeSentToInbox(SignalEnvelope<?, ?, ?> signal, Optional<I> entityId) {
        checkNotNull(signal);
        checkNotNull(entityId);

        return entityId.map(id -> sentToInbox(signal, id))
                       .orElseGet(() -> noTargetsToRoute(signal));
    }

    /**
     * Returns an outcome, which tells that the passed event
     * was sent to several inboxes of entities with the passed identifiers.
     *
     * <p>In case an empty set of entity IDs was passed, returns an outcome
     * telling there were {@linkplain #noTargetsToRoute(SignalEnvelope) no targets}
     * to route the signal to.
     *
     * @param event
     *         the event that has been sent to inboxes
     * @param entityIds
     *         identifiers of entities to whose inboxes the event
     *         has been sent
     */
    public static <I> DispatchOutcome sentToInbox(EventEnvelope event, Set<I> entityIds) {
        checkNotNull(event);
        checkNotNull(entityIds);

        if (entityIds.isEmpty()) {
            return noTargetsToRoute(event);
        }

        var addresses = inboxAddressesOf(entityIds);
        var outcome = withMessageId(event.messageId())
                .setSentToInbox(addresses)
                .build();
        return outcome;
    }

    private static <I> InboxAddresses inboxAddressOf(I entityId) {
        var address = InboxAddresses
                .newBuilder()
                .addId(Identifier.pack(entityId))
                .build();
        return address;
    }

    private static <I> InboxAddresses inboxAddressesOf(Set<I> entityIds) {
        var builder = InboxAddresses.newBuilder();
        for (var id : entityIds) {
            var packed = Identifier.pack(id);
            builder.addId(packed);
        }
        return builder.build();
    }

    /**
     * Returns an outcome signifying that the given event has been published
     * to a remote channel, most likely, to another Bounded Context.
     *
     * @param event
     *         the event that has been published
     */
    public static DispatchOutcome publishedToRemote(EventEnvelope event) {
        checkNotNull(event);
        var outcome = withMessageId(event.messageId())
                .setPublishedToRemote(true)
                .build();
        return outcome;
    }

    /**
     * Returns an outcome telling that the given signal has been passed to the asynchronous
     * execution of a Bounded Context, so its handler gets it outside the dispatching thread.
     *
     * @param signal
     *         the signal that has been passed to the execution
     */
    public static DispatchOutcome sentToAsyncExecution(SignalEnvelope<?, ?, ?> signal) {
        checkNotNull(signal);
        var outcome = withMessageId(signal.messageId())
                .setSentToAsyncExecution(true)
                .build();
        return outcome;
    }

    /**
     * Returns an outcome telling that during the dispatching, there were no target entities
     * to route the signal to.
     *
     * @param signal
     *         the dispatched signal
     */
    private static DispatchOutcome noTargetsToRoute(SignalEnvelope<?, ?, ?> signal) {
        checkNotNull(signal);
        var outcome = withMessageId(signal.messageId())
                .setNoTargetsToRoute(true)
                .build();
        return outcome;
    }

    /**
     * Returns an outcome telling that the event was ignored by the target.
     *
     * <p>Such a scenario is typical for cases in which a target has a filter set
     * for incoming events, which the event does not pass.
     *
     * @param reason
     *         why the event was ignored
     */
    public static DispatchOutcome ignored(EventEnvelope event, String reason) {
        checkNotNull(event);
        checkNotEmptyOrBlank(reason);
        var ignore = Ignore.newBuilder()
                .setReason(reason)
                .build();
        var outcome = withMessageId(event.messageId())
                .setIgnored(ignore)
                .build();
        return outcome;
    }

    /**
     * Returns an outcome telling that the {@linkplain Where argument filters} of the target
     * rejected the event.
     *
     * @param target
     *         the class of the event receiver
     * @param event
     *         the dispatched event
     */
    public static DispatchOutcome ignored(ModelClass<?> target, EventEnvelope event) {
        checkNotNull(target);
        checkNotNull(event);
        var reason = format("`@%s` filters in `%s` rejected event %s[%s]",
                            Where.class.getSimpleName(), target,
                            event.messageTypeName(), event.id().value());
        return ignored(event, reason);
    }
}
