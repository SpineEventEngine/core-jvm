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
import io.spine.server.event.React;
import io.spine.test.delivery.AddNumber;
import io.spine.test.delivery.Calc;
import io.spine.test.delivery.NumberAdded;
import io.spine.test.delivery.NumberReacted;

/**
 * A calculator that is only capable of adding integer numbers.
 */
public class CalcAggregate extends Aggregate<String, Calc, Calc.Builder> {

    @Assign
    NumberAdded handle(AddNumber command) {
        var value = command.getValue();
        var event = NumberAdded.newBuilder()
                .setCalculatorId(id())
                .setValue(value)
                .build();
        addToSum(event);
        return event;
    }

    @React
    NumberAdded on(NumberReacted event) {
        var added = NumberAdded.newBuilder()
                .setCalculatorId(event.getCalculatorId())
                .setValue(event.getValue())
                .build();
        addToSum(added);
        return added;
    }

    private void addToSum(NumberAdded event) {
        var currentSum = builder().getSum();
        builder()
                .setId(event.getCalculatorId())
                .setSum(currentSum + event.getValue());
    }
}
