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

package io.spine.server.type;

import io.spine.base.CommandMessage;
import io.spine.core.Command;
import io.spine.core.CommandContext;
import io.spine.core.CommandId;
import io.spine.core.TenantId;
import io.spine.type.TypeName;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * The holder of a {@code Command} that provides convenient access to its properties.
 */
public final class CommandEnvelope
        extends AbstractMessageEnvelope<CommandId, Command, CommandContext>
        implements SignalEnvelope<CommandId, Command, CommandContext> {

    /** The command class. */
    private final CommandClass commandClass;

    private CommandEnvelope(Command command) {
        super(command);
        this.commandClass = CommandClass.of(command.enclosedMessage());
    }

    /**
     * Creates an instance with the passed command.
     */
    public static CommandEnvelope of(Command command) {
        checkNotNull(command);
        return new CommandEnvelope(command);
    }

    /**
     * Obtains the enclosed command object.
     */
    public Command command() {
        return outerObject();
    }

    /**
     * Obtains the tenant ID of the command.
     */
    @Override
    public TenantId tenantId() {
        return command().tenant();
    }

    /**
     * Obtains the command ID.
     */
    @Override
    public CommandId id() {
        return command().getId();
    }

    /**
     * Obtains the command message.
     */
    @Override
    public CommandMessage message() {
        return command().enclosedMessage();
    }

    /**
     * Obtains the command class.
     */
    @Override
    public CommandClass messageClass() {
        return commandClass;
    }

    /**
     * Obtains the command context.
     */
    @Override
    public CommandContext context() {
        return outerObject().context();
    }

    /**
     * Obtains {@link TypeName} of the command message.
     */
    public TypeName messageTypeName() {
        return TypeName.of(message());
    }
}
