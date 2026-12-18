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

import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.test.delivery.Receptionist;
import io.spine.test.delivery.command.TurnConditionerOff;
import io.spine.test.delivery.command.TurnConditionerOn;
import io.spine.test.delivery.event.ConditionerTurnedOff;
import io.spine.test.delivery.event.ConditionerTurnedOn;

import static io.spine.util.Exceptions.newIllegalStateException;

public final class ReceptionistAggregate
        extends Aggregate<String, Receptionist, Receptionist.Builder> {

    public static final String FAILURE_MESSAGE = "Receptionist failed to apply an event.";

    private static boolean failInAppliers = false;

    @Assign
    @SuppressWarnings("ResultOfMethodCallIgnored" /* Using Proto builder. */)
    ConditionerTurnedOn handler(TurnConditionerOn cmd) {
        var event = ConditionerTurnedOn.newBuilder()
                .setReceptionist(id())
                .build();
        maybeFail();
        var newValue = builder().getHowManyCmdsHandled() + 1;
        builder().setId(event.getReceptionist())
                 .setHowManyCmdsHandled(newValue);
        return event;
    }

    @Assign
    @SuppressWarnings("ResultOfMethodCallIgnored" /* Using Proto builder. */)
    ConditionerTurnedOff handler(TurnConditionerOff cmd) {
        var event = ConditionerTurnedOff.newBuilder()
                .setReceptionist(id())
                .build();
        maybeFail();
        var newValue = builder().getHowManyCmdsHandled() + 1;
        builder().setId(event.getReceptionist())
                 .setHowManyCmdsHandled(newValue);
        return event;
    }

    private static void maybeFail() throws IllegalStateException {
        if (failInAppliers) {
            throw newIllegalStateException(FAILURE_MESSAGE);
        }
    }

    public static void makeApplierFail() {
        failInAppliers = true;
    }

    public static void makeApplierPass() {
        failInAppliers = false;
    }
}
