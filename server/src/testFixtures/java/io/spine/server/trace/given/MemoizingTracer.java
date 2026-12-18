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

package io.spine.server.trace.given;

import com.google.protobuf.Message;
import io.spine.core.MessageId;
import io.spine.core.Signal;
import io.spine.server.trace.AbstractTracer;
import io.spine.system.server.EntityTypeName;
import io.spine.type.TypeName;

import java.util.Set;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.collect.Sets.newHashSet;
import static io.spine.base.Identifier.pack;

/**
 * An implementation of {@link io.spine.server.trace.Tracer} that memoizes the entities that
 * process the given message.
 */
public final class MemoizingTracer extends AbstractTracer {

    private final Set<MessageId> receivers = newHashSet();

    MemoizingTracer(Signal<?, ?, ?> signal) {
        super(signal);
    }

    public boolean isReceiver(Message entityId, TypeName entityStateType) {
        checkNotNull(entityId);
        var id = MessageId.newBuilder()
                .setId(pack(entityId))
                .setTypeName(entityStateType.value())
                .build();
        return receivers.contains(id);
    }

    @Override
    public void processedBy(MessageId receiver, EntityTypeName receiverType) {
        checkNotNull(receiver);
        var idWithoutVersion = receiver.toBuilder()
                .clearVersion()
                .build();
        receivers.add(idWithoutVersion);
    }

    @Override
    public void close() {
        // NOP.
    }
}
