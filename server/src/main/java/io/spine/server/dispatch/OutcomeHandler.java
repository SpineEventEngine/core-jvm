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

/**
 * A {@link DispatchOutcome} handler.
 *
 * <p>The handler receives one of the {@code DispatchOutcome} result options, such as
 * {@code Success}, {@code Error}, {@code Interruption} or {@code Ignore}.
 *
 * <p>It may also receive the {@code exhaust} of the {@code Success} result — list of produced
 * {@code Event}s or {@code Command}s or a {@code rejection} event.
 *
 * @param <T>
 *         Protobuf {@code Message} or {@code List} of messages
 */
@FunctionalInterface
public interface OutcomeHandler<T> {

    /**
     * Handles {@code DispatchOutcome} result option.
     */
    void handle(T outcomeResult);
}
