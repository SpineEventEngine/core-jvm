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
import io.spine.server.entity.given.tx.event.TxCreated;
import io.spine.server.entity.given.tx.event.TxErrorRequested;
import io.spine.server.entity.given.tx.event.TxStateErrorRequested;
import io.spine.server.event.NoReaction;
import io.spine.server.event.React;
import io.spine.server.procman.ProcessManager;

import java.util.List;

import static com.google.common.collect.Lists.newLinkedList;

/**
 * Test environment Process Manager for {@link io.spine.server.procman.PmTransactionTest}.
 */
public class TxProcessManager extends ProcessManager<Id, PmState, PmState.Builder> {

    private final List<Message> receivedEvents = newLinkedList();

    public TxProcessManager(Id id) {
        super(id);
    }

    @React
    NoReaction event(TxCreated e) {
        receivedEvents.add(e);
        builder().setId(id())
                 .setName(e.getName());
        return noReaction();
    }

    /**
     * Always throws {@code RuntimeException} to emulate the case of an error in
     * a reacting method of a Process Manager.
     *
     * @see io.spine.server.procman.PmTransactionTest#failingInHandler()
     */
    @React
    NoReaction event(TxErrorRequested e) {
        throw new RuntimeException("that tests the tx behaviour for process manager");
    }

    @React
    NoReaction event(TxStateErrorRequested e) {
        // By convention, the first field of state is required.
        // Clearing it should fail the validation when the transaction is committed.
        builder().clearId();
        return noReaction();
    }

    public List<Message> receivedEvents() {
        return ImmutableList.copyOf(receivedEvents);
    }
}
