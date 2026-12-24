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

package io.spine.server.entity.given.tx;

import com.google.common.collect.ImmutableList;
import com.google.protobuf.Message;
import io.spine.core.CommandContext;
import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.server.entity.given.tx.command.TxCreate;
import io.spine.server.entity.given.tx.event.TxCreated;
import io.spine.server.entity.given.tx.event.TxErrorRequested;
import io.spine.server.entity.given.tx.event.TxStateErrorRequested;
import io.spine.server.event.NoReaction;
import io.spine.server.event.React;

import java.util.List;

import static com.google.common.collect.Lists.newArrayList;

/**
 * Test environment aggregate for {@link io.spine.server.aggregate.AggregateTransactionTest}.
 */
public class TxAggregate extends Aggregate<Id, AggregateState, AggregateState.Builder> {

    private final List<Message> receivedEvents = newArrayList();

    public TxAggregate(Id id) {
        super(id);
    }

    @Assign
    TxCreated handle(TxCreate cmd, CommandContext ctx) {
        return TxCreated
                .newBuilder()
                .setId(cmd.getId())
                .setName(cmd.getName())
                .build();
    }

    @React
    NoReaction event(TxCreated e) {
        receivedEvents.add(e);
        builder().setId(id())
                 .setName(e.getName());
        return noReaction();
    }

    /**
     * Always throws {@code RuntimeException} to emulate an error in a reacting method of
     * a failing Aggregate.
     *
     * @see io.spine.server.aggregate.AggregateTransactionTest#failingInHandler()
     */
    @React
    NoReaction event(TxErrorRequested e) {
        throw new RuntimeException("that tests the tx behaviour");
    }

    @React
    NoReaction event(TxStateErrorRequested e) {
        // By convention the first field of state is required.
        // Clearing it should fail the validation when the transaction is committed.
        builder().clearId();
        return noReaction();
    }

    public List<Message> receivedEvents() {
        return ImmutableList.copyOf(receivedEvents);
    }
}
