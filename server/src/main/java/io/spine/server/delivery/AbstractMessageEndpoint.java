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

import io.spine.annotation.Internal;
import io.spine.base.Error;
import io.spine.base.Errors;
import io.spine.base.Identifier;
import io.spine.base.Mistake;
import io.spine.server.dispatch.DispatchOutcome;
import io.spine.server.type.SignalEnvelope;
import io.spine.string.Stringifiers;

import static java.lang.String.format;

/**
 * An abstract base for message endpoints.
 *
 * <p>Upon a run-time dispatching, catches all {@code Exception}s thrown,
 * and transforms them into a {@link DispatchOutcome}.
 *
 * @param <I>
 *         the type of target identifier
 * @param <M>
 *         the type of message envelope being delivered
 */
@Internal
public abstract class AbstractMessageEndpoint<I, M extends SignalEnvelope<?, ?, ?>>
        implements MessageEndpoint<I, M> {

    /** The message that needs to be dispatched. */
    private final M envelope;

    protected AbstractMessageEndpoint(M envelope) {
        this.envelope = envelope;
    }

    /**
     * {@inheritDoc}
     *
     * <p>All {@code Exception}s that may occur during
     * the {@linkplain #performDispatch(Object) dispatching} are caught
     * and transformed into an erroneous {@code DispatchOutcome},
     * except for {@link Mistake}s, which are rethrown.
     */
    @Override
    @SuppressWarnings("OverlyBroadCatchBlock")  /* Handling all exceptions, by design. */
    public final DispatchOutcome dispatchTo(I targetId) {
        try {
            var outcome = performDispatch(targetId);
            return outcome;
        } catch (Mistake m) {
            throw m;
        } catch (Exception e) {
            return onFailedDispatch(e, targetId);
        }
    }

    /**
     * Performs actual dispatching of the signal to the respective target by the passed ID.
     *
     * @param targetId
     *         the ID of the target to which the signal should be dispatched
     * @return an outcome of the dispatch operation
     */
    protected abstract DispatchOutcome performDispatch(I targetId);

    private DispatchOutcome onFailedDispatch(Exception failure, I targetId) {
        var error = failureToError(failure, targetId);
        var outcome = DispatchOutcome.newBuilder()
                .setPropagatedSignal(envelope.messageId())
                .setError(error)
                .build();
        return outcome;
    }

    private Error failureToError(Exception failure, I targetId) {
        var error = Errors.fromThrowable(failure);
        var repoName = repository().getClass().getSimpleName();
        var message =
                format("Runtime error when dispatching signal `%s` " +
                               "to the entity with ID `%s` of repository `%s`. %s",
                       Stringifiers.toString(envelope.message()),
                       Identifier.toString(targetId),
                       repoName,
                       error.getMessage());
        var result = error.toBuilder()
                .setMessage(message)
                .build();
        return result;
    }

    /**
     * Obtains the envelope of the message processed by this endpoint.
     */
    protected final M envelope() {
        return envelope;
    }
}
