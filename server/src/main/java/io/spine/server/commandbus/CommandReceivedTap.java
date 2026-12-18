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

package io.spine.server.commandbus;

import io.spine.core.Ack;
import io.spine.core.Command;
import io.spine.server.type.CommandEnvelope;
import io.spine.system.server.WriteSideFunction;
import io.spine.system.server.event.CommandReceived;

import java.util.Optional;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * A {@link CommandBus} filter that watches the commands as they appear in the bus.
 *
 * <p>The filter notifies the {@link io.spine.system.server.SystemContext SystemContext} about
 * new commands with a {@link CommandReceived} system event.
 *
 * <p>The filter never terminates the command processing, i.e. {@link #filter(CommandEnvelope)}
 * always returns an empty value.
 */
final class CommandReceivedTap implements CommandFilter {

    private final WriteSideFunction writeSideFunction;

    CommandReceivedTap(WriteSideFunction function) {
        this.writeSideFunction = checkNotNull(function);
    }

    @Override
    public Optional<Ack> filter(CommandEnvelope envelope) {
        var systemEvent = systemEvent(envelope.command());
        var tenantId = envelope.tenantId();
        var writeSide = writeSideFunction.get(tenantId);
        writeSide.postEvent(systemEvent, envelope.asMessageOrigin());
        return letPass();
    }

    private static CommandReceived systemEvent(Command domainCommand) {
        var result = CommandReceived.newBuilder()
                .setId(domainCommand.getId())
                .setPayload(domainCommand)
                .build();
        return result;
    }
}
