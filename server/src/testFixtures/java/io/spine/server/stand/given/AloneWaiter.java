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

package io.spine.server.stand.given;

import io.spine.server.command.AbstractAssignee;
import io.spine.server.command.Assign;
import io.spine.test.integration.command.PlaceOrder;
import io.spine.test.integration.event.OrderPlaced;

/**
 * A standalone command assignee to use in {@code StandSpec}.
 */
public final class AloneWaiter extends AbstractAssignee {

    private int ordersPlaced = 0;

    @Assign
    OrderPlaced handler(PlaceOrder command) {
        var id = command.getId();
        var placed = OrderPlaced.newBuilder()
                .setId(id)
                .build();
        ordersPlaced++;
        return placed;
    }

    /**
     * Returns the number of orders placed by this waiter.
     */
    public int ordersPlaced() {
        return ordersPlaced;
    }
}
