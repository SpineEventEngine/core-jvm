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

package io.spine.server.entity;

import io.spine.annotation.Internal;
import io.spine.server.delivery.AbstractMessageEndpoint;
import io.spine.server.dispatch.DispatchOutcome;
import io.spine.server.type.SignalEnvelope;

/**
 * Abstract base for endpoints handling messages sent to entities.
 *
 * <p>Loading and storing an entity is a tenant-sensitive operation,
 * which must be performed in the context of the tenant ID in which
 * the message we dispatch was originated.
 *
 * @param <I> the type of entity IDs
 * @param <E> the type of entities
 * @param <M> the type of message envelopes
 */
@Internal
public abstract class EntityMessageEndpoint<I,
                                            E extends Entity<I, ?>,
                                            M extends SignalEnvelope<?, ?, ?>>
        extends AbstractMessageEndpoint<I, M> {

    /** The repository that created this endpoint. */
    private final Repository<I, E> repository;

    protected EntityMessageEndpoint(Repository<I, E> repository, M envelope) {
        super(envelope);
        this.repository = repository;
    }

    /**
     * The callback invoked after the message is dispatched to an entity with the given ID.
     */
    protected abstract void afterDispatched(I entityId);

    /**
     * Invokes entity-specific method for dispatching the message.
     */
    protected abstract DispatchOutcome invokeDispatcher(E entity);

    /**
     * Stores the entity if it was modified during message dispatching.
     *
     * @param entity the entity to store
     */
    protected final void store(E entity) {
        var isModified = isModified(entity);
        if (isModified) {
            onModified(entity);
        } else {
            onEmptyResult(entity);
        }
    }

    /**
     * Verifies whether the entity was modified during the message dispatching.
     */
    protected abstract boolean isModified(E entity);

    /**
     * Callback to perform operations if the entity was modified during message dispatching.
     */
    protected abstract void onModified(E entity);

    /**
     * Allows derived classes to handle an empty list of uncommitted events returned by
     * the entity in response to the message.
     */
    protected abstract void onEmptyResult(E entity);

    /**
     * Obtains the parent repository of this endpoint.
     */
    @Override
    public Repository<I, E> repository() {
        return repository;
    }
}
