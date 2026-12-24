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

package io.spine.system.server.given.diagnostics;

import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.server.event.NoReaction;
import io.spine.server.event.React;
import io.spine.system.server.test.TextValidated;
import io.spine.system.server.test.ValidateAndSet;
import io.spine.system.server.test.Validated;
import io.spine.system.server.test.ValidatedId;

public final class ValidatedAggregate extends Aggregate<ValidatedId, Validated, Validated.Builder> {

    @Assign
    TextValidated handle(ValidateAndSet command) {
        return TextValidated
                .newBuilder()
                .setId(id())
                .setValidText(command.getTextToValidate())
                .build();
    }

    /**
     * Applies the {@link TextValidated} event to the aggregate state.
     *
     * <p>Since the event-sourcing cutover the state mutation that used to live in an
     * {@code @Apply} applier runs here, in the reaction to the event. An invalid value therefore
     * surfaces as a constraint violation <em>as a result of an event</em>: the transaction fails
     * when the resulting state is validated, and the framework emits a {@code ConstraintViolated}
     * whose {@code last_message} is this event.
     */
    @React
    NoReaction on(TextValidated event) {
        builder().setId(event.getId())
                 .setOnlyLetters(event.getValidText());
        return noReaction();
    }
}
