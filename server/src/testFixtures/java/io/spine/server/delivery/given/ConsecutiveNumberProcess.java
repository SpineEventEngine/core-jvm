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

package io.spine.server.delivery.given;

import io.spine.server.command.Assign;
import io.spine.server.procman.ProcessManager;
import io.spine.server.tuple.Pair;
import io.spine.test.delivery.ConsecutiveNumber;
import io.spine.test.delivery.EmitNextNumber;
import io.spine.test.delivery.NegativeNumberEmitted;
import io.spine.test.delivery.PositiveNumberEmitted;

/**
 * A process manager that emits the consecutive positive and negative numbers upon
 * each next {@code EmitNextNumber} command.
 */
public final class ConsecutiveNumberProcess
        extends ProcessManager<String, ConsecutiveNumber, ConsecutiveNumber.Builder> {

    @Assign
    Pair<PositiveNumberEmitted, NegativeNumberEmitted> handle(EmitNextNumber cmd) {
        var id = cmd.getId();
        builder().setId(id);
        var iteration = state().getIteration();
        var nextValue = iteration + 1;
        builder().setIteration(nextValue);
        var positiveNumberEmitted = PositiveNumberEmitted.newBuilder()
                .setId(id)
                .setValue(nextValue)
                .build();

        var negativeNumberEmitted = NegativeNumberEmitted.newBuilder()
                .setId(id)
                .setValue(-1 * nextValue)
                .build();
        return Pair.of(positiveNumberEmitted, negativeNumberEmitted);
    }
}
