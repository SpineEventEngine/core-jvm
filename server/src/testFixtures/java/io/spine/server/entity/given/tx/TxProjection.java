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
import io.spine.core.Subscribe;
import io.spine.server.entity.given.tx.ProjectionState.ProjectionType;
import io.spine.server.entity.given.tx.event.TxCreated;
import io.spine.server.entity.given.tx.event.TxErrorRequested;
import io.spine.server.entity.given.tx.event.TxStateErrorRequested;
import io.spine.server.projection.Projection;

import java.util.List;

import static com.google.common.collect.Lists.newLinkedList;
import static io.spine.server.entity.given.tx.ProjectionState.ProjectionType.USEFUL;
import static io.spine.server.entity.given.tx.ProjectionState.ProjectionType.VERY_USEFUL;

/**
 * Test environment projection for {@link io.spine.server.projection.ProjectionTransactionTest}.
 */
public final class TxProjection
        extends Projection<Id, ProjectionState, ProjectionState.Builder> {

    private final List<Message> receivedEvents = newLinkedList();

    private final boolean isNullType;

    public TxProjection(Id id, boolean isNullType) {
        super(id);
        this.isNullType = isNullType;
    }

    public TxProjection(Id id) {
        this(id, false);
    }

    @Subscribe
    void event(TxCreated e) {
        receivedEvents.add(e);
        builder().setId(id())
                 .setName(e.getName());
    }

    /**
     * Always throws {@code RuntimeException} to emulate an error in
     * a subscribing method of a Projection.
     *
     * @see io.spine.server.projection.ProjectionTransactionTest#failingInHandler
     */
    @Subscribe
    @SuppressWarnings("DoNotCallSuggester") /* Does not apply to this test env. class. */
    void event(TxErrorRequested e) {
        throw new RuntimeException("that tests the projection tx behaviour");
    }

    @Subscribe
    void event(TxStateErrorRequested e) {
        // By convention, the first field of the state is required.
        // Clearing it should fail the validation when the transaction is committed.
        builder().clearId();
    }

    public List<Message> receivedEvents() {
        return ImmutableList.copyOf(receivedEvents);
    }

    @Override
    protected void onBeforeCommit() {
        updateNameLength();
        updateTypeValue();
    }

    private void updateTypeValue() {
        var newTypeValue = typeValueOf(isNullType);
        builder().setType(newTypeValue);
    }

    private void updateNameLength() {
        var newLengthValue = calculateLength(builder().getName());
        builder().setNameLength(newLengthValue);
    }

    public static ProjectionType typeValueOf(boolean isNullType) {
        return isNullType
               ? USEFUL
               : VERY_USEFUL;
    }

    public static int calculateLength(String name) {
        var lengthValue = name.length();
        return lengthValue;
    }
}
