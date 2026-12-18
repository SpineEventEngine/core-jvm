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

import io.spine.base.Error;
import io.spine.core.Event;
import io.spine.validation.NonValidated;

/**
 * An implementation of a {@code TransactionListener} that does not set any behavior for its
 * callbacks.
 *
 * @param <I>
 *         ID type of the entity under transaction
 */
final class SilentWitness<I> implements TransactionListener<I> {

    @Override
    public void onBeforePhase(Phase<I> phase) {
        // Do nothing.
    }

    @Override
    public void onAfterPhase(Phase<I> phase) {
        // Do nothing.
    }

    @Override
    public void onBeforeCommit(@NonValidated EntityRecord entityRecord) {
        // Do nothing.
    }

    @Override
    public void onTransactionFailed(Error cause, @NonValidated EntityRecord record) {
        // Do nothing.
    }

    @Override
    public void onTransactionFailed(Event cause, @NonValidated EntityRecord entityRecord) {
        // Do nothing.
    }

    @Override
    public void onAfterCommit(EntityRecordChange change) {
        // Do nothing.
    }
}
