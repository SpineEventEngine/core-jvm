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

package io.spine.server.entity.given;

import com.google.common.collect.ImmutableList;
import io.spine.base.Error;
import io.spine.core.Event;
import io.spine.server.entity.EntityRecord;
import io.spine.server.entity.EntityRecordChange;
import io.spine.server.entity.Phase;
import io.spine.server.entity.TransactionListener;
import io.spine.validation.NonValidated;

import java.util.List;

import static com.google.common.collect.Lists.newLinkedList;

/**
 * An implementation of {@link TransactionListener} that memoizes all arguments received in the
 * callbacks.
 *
 * @param <I>
 *         ID type of the entity under transaction
 */
public final class MemoizingTransactionListener<I> implements TransactionListener<I> {

    private final List<Phase<I>> phasesOnAfter = newLinkedList();

    private Error lastError;

    @Override
    public void onAfterPhase(Phase<I> phase) {
        phasesOnAfter.add(phase);
    }

    public ImmutableList<Phase<I>> phasesOnAfter() {
        return ImmutableList.copyOf(phasesOnAfter);
    }

    @Override
    public void onTransactionFailed(Error cause, @NonValidated EntityRecord entityRecord) {
        lastError = cause;
    }

    public Error lastError() {
        return lastError;
    }

    @Override
    public void onBeforePhase(Phase<I> phase) {
        // Do nothing.
    }

    @Override
    public void onBeforeCommit(@NonValidated EntityRecord entityRecord) {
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
