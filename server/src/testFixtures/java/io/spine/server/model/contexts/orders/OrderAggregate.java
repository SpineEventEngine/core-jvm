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

package io.spine.server.model.contexts.orders;

import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.test.model.contexts.orders.Order;
import io.spine.test.model.contexts.orders.OrderId;
import io.spine.test.model.contexts.orders.command.AddItem;
import io.spine.test.model.contexts.orders.command.CreateOrder;
import io.spine.test.model.contexts.orders.event.ItemAdded;
import io.spine.test.model.contexts.orders.event.OrderCreated;

class OrderAggregate extends Aggregate<OrderId, Order, Order.Builder> {

    private OrderAggregate(OrderId id) {
        super(id);
    }

    @Assign
    OrderCreated handle(CreateOrder cmd) {
        var event = OrderCreated
                .newBuilder()
                .setId(cmd.getId())
                .setOrder(Order.newBuilder()
                               .setId(cmd.getId())
                               .setName(cmd.getName()))
                .build();
        builder().mergeFrom(event.getOrder());
        return event;
    }

    @Assign
    ItemAdded handle(AddItem cmd) {
        var event = ItemAdded
                .newBuilder()
                .setId(cmd.getId())
                .setItem(cmd.getItem())
                .build();
        builder().addItem(event.getItem());
        return event;
    }
}
