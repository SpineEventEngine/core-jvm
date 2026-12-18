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

package io.spine.server.model;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.google.protobuf.Message;
import io.spine.base.RejectionMessage;
import io.spine.type.TypeName;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;

import static com.google.common.collect.ImmutableList.toImmutableList;
import static java.lang.String.format;

/**
 * Result of a handler method processing a signal.
 *
 * <p>A handler method may return several types of objects. A {@code MessageResult} converts
 * a generic returned value into a required format.
 */
final class MethodResult {

    @SuppressWarnings("InlineFormatString") // Too long to inline.
    private static final String RETURNED_REJECTION_ERROR_TEMPLATE =
            "Rejection %s returned from a handler method. Rejections must be thrown instead.";

    /**
     * The ignored message types.
     *
     * <p>Messages of these types should not be posted to the system.
     */
    private static final ImmutableSet<Message> IGNORED_MESSAGES =
            ImmutableSet.copyOf(ReceptorRules.ignoredResults);

    private final ImmutableList<Message> messages;

    private MethodResult(ImmutableList<Message> messages) {
        this.messages = messages;
    }

    /**
     * Tells if this result is empty.
     */
    boolean isEmpty() {
        return messages.isEmpty();
    }

    static MethodResult from(@Nullable Object rawMethodOutput) {
        var messages = toMessages(rawMethodOutput);
        messages.forEach(MethodResult::checkNotRejection);
        messages.forEach(DeprecatedResults::checkNotDeprecated);
        var filtered = filterIgnored(messages);
        return new MethodResult(filtered);
    }

    private static List<Message> toMessages(@Nullable Object output) {
        if (output == null) {
            return ImmutableList.of();
        } else if (output instanceof Optional) {
            // Allow `Optional` for event reactions and command generation in response to events.
            var optional = (Optional<?>) output;
            return optional.map(MethodResult::singleton)
                           .orElse(ImmutableList.of());
        } else if (output instanceof Iterable) {
            @SuppressWarnings("unchecked")
            var messages = (Iterable<Message>) output;
            return ImmutableList.copyOf(messages);
        } else {
            // Another type of result is single event message (as Message).
            return singleton(output);
        }
    }

    private static List<Message> singleton(Object messageDisguised) {
        var message = (Message) messageDisguised;
        return ImmutableList.of(message);
    }

    /**
     * Filters the list removing instances of the {@linkplain #IGNORED_MESSAGES ignored types}.
     */
    private static ImmutableList<Message> filterIgnored(List<Message> messages) {
        var result = messages
                .stream()
                .filter(message -> !IGNORED_MESSAGES.contains(message))
                .collect(toImmutableList());
        return result;
    }

    /**
     * Tells if a result of a given {@code resultType} should be ignored.
     */
    static boolean isIgnored(Class<? extends Message> resultType) {
        return IGNORED_MESSAGES.stream()
                               .anyMatch(m -> m.getClass()
                                               .isAssignableFrom(resultType));
    }

    /**
     * Obtains the method result as a list of messages.
     *
     * @param messageType
     *         class of messages used; not used by the method, required only to satisfy the compiler
     * @param <T>
     *         the type of the messages
     * @return list of messages
     */
    <T extends Message> ImmutableList<T> messages(
            @SuppressWarnings("unused") Class<T> messageType) {
        @SuppressWarnings("unchecked")
        var castMessages = (ImmutableList<T>) this.messages;
        return castMessages;
    }

    private static void checkNotRejection(Message message) {
        if (message instanceof RejectionMessage) {
            throw new IllegalOutcomeException(format(
                    RETURNED_REJECTION_ERROR_TEMPLATE, TypeName.of(message)
            ));
        }
    }
}
