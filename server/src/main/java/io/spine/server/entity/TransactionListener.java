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
import io.spine.base.Error;
import io.spine.core.Event;
import io.spine.validation.NonValidated;

/**
 * A common contract for the {@linkplain Transaction transaction} listeners.
 *
 * <p>Provides an ability to add callbacks to the transaction execution stages.
 *
 * @param <I>
 *         ID type of the entity under transaction
 */
@Internal
public interface TransactionListener<I> {

    /**
     * A callback invoked before applying a {@linkplain Phase transaction phase}.
     *
     * @param phase
     *         the phase that is being applied
     */
    void onBeforePhase(Phase<I> phase);

    /**
     * A callback invoked after applying a {@linkplain Phase transaction phase}.
     *
     * <p>This callback is invoked for both successfully applied and failed phases.
     *
     * @param phase
     *         the phase that was applied before this callback is invoked
     */
    void onAfterPhase(Phase<I> phase);

    /**
     * A callback invoked before committing the transaction.
     *
     * @param entityRecord
     *         the entity modified within the transaction
     * @apiNote The {@code entityRecord} is {@code @NonValidated} because the changes
     *         are not yet committed and it's not possible to guarantee that the record
     *         will be valid.
     */
    void onBeforeCommit(@NonValidated EntityRecord entityRecord);

    /**
     * A callback invoked if the commit has failed.
     *
     * @param cause
     *         the error that caused the commit failure
     * @param entityRecord
     *         the uncommitted entity state
     * @apiNote The {@code entityRecord} is {@code @NonValidated} because the transaction
     *         failed and it's not possible to guarantee that the record is valid.
     */
    void onTransactionFailed(Error cause, @NonValidated EntityRecord entityRecord);

    /**
     * A callback invoked if the commit has failed due to a Rejection.
     *
     * @param cause
     *         the rejection that caused the commit failure
     * @param entityRecord
     *         the uncommitted entity state
     * @apiNote The {@code entityRecord} is {@code @NonValidated} because the transaction
     *         failed and it's not possible to guarantee that the record is valid.
     */
    void onTransactionFailed(Event cause, @NonValidated EntityRecord entityRecord);

    /**
     * A callback invoked after a successful commit.
     *
     * @param change
     *         the change of the entity under transaction
     */
    void onAfterCommit(EntityRecordChange change);
}
