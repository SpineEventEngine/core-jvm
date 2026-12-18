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

package io.spine.server.projection;

import io.spine.base.ProjectionState;
import io.spine.server.delivery.event.CatchUpStarted;
import io.spine.server.dispatch.DispatchOutcome;
import io.spine.server.entity.Repository;
import io.spine.server.type.EventEnvelope;
import io.spine.type.TypeName;

import static io.spine.server.dispatch.DispatchOutcomes.successfulOutcome;

/**
 * Dispatches an event to projections during the catch-up.
 *
 * <p>Handles the special {@link CatchUpStarted} event by deleting the state of the target
 * projection instance.
 *
 * @param <I>
 *         the type of IDs of projections
 * @param <P>
 *         the type of projections
 * @param <S>
 *         the type of projection states
 */
final class CatchUpEndpoint<I, P extends Projection<I, S, ?>, S extends ProjectionState<I>>
        extends ProjectionEndpoint<I, P, S> {

    private static final TypeName CATCH_UP_STARTED =
            TypeName.from(CatchUpStarted.getDescriptor());

    private CatchUpEndpoint(Repository<I, P> repository, EventEnvelope event) {
        super(repository, event);
    }

    static <I, P extends Projection<I, S, ?>, S extends ProjectionState<I>>
    CatchUpEndpoint<I, P, S> of(ProjectionRepository<I, P, ?> repository, EventEnvelope event) {
        return new CatchUpEndpoint<>(repository, event);
    }

    /**
     * Does nothing, as no lifecycle events should be emitted during the catch-up.
     */
    @Override
    protected void afterDispatched(I entityId) {
        // do nothing.
    }

    @Override
    protected DispatchOutcome performDispatch(I entityId) {
        var actualTypeName = envelope().messageTypeName();
        if (CATCH_UP_STARTED.equals(actualTypeName)) {
            onCatchUpStarted(entityId);
            return successfulOutcome(envelope().messageId());
        } else {
            return super.performDispatch(entityId);
        }
    }

    private void onCatchUpStarted(I entityId) {
        var repository = repository();
        var event = (CatchUpStarted) envelope().message();
        repository.recordStorage()
                  .delete(entityId);
        repository.lifecycleOf(entityId)
                  .onEntityPreparedForCatchUp(event.getId());
    }
}
