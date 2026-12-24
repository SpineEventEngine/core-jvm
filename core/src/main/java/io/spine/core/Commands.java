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

package io.spine.core;

import com.google.protobuf.Message;
import com.google.protobuf.util.Timestamps;
import io.spine.annotation.SPI;
import io.spine.base.CommandMessage;
import io.spine.string.Stringifier;
import io.spine.string.StringifierRegistry;

import java.util.List;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.protobuf.Messages.ensureUnpacked;

/**
 * Client-side utilities for working with commands.
 */
@SPI
public final class Commands {

    private static final Stringifier<CommandId> idStringifier = new CommandIdStringifier();

    static {
        StringifierRegistry.instance()
                           .register(idStringifier(), CommandId.class);
    }

    /** Prevent instantiation of this utility class. */
    private Commands() {
    }

    /**
     * Extracts a command message if the passed instance is a {@link Command} object or
     * {@link com.google.protobuf.Any Any}, otherwise returns the passed message.
     */
    public static CommandMessage ensureMessage(Message commandOrMessage) {
        checkNotNull(commandOrMessage);
        if (commandOrMessage instanceof Command command) {
            return command.enclosedMessage();
        }
        var unpacked = (CommandMessage) ensureUnpacked(commandOrMessage);
        return unpacked;
    }

    /**
     * Sorts the given command request list by command timestamp value.
     *
     * @param commands the command list to sort
     */
    public static void sort(List<Command> commands) {
        checkNotNull(commands);
        commands.sort((c1, c2) -> Timestamps.compare(c1.timestamp(), c2.timestamp()));
    }

    /**
     * Obtains stringifier for command IDs.
     */
    public static Stringifier<CommandId> idStringifier() {
        return idStringifier;
    }

    /**
     * The stringifier for command IDs.
     */
    static class CommandIdStringifier extends Stringifier<CommandId> {
        @Override
        protected String toString(CommandId commandId) {
            var result = commandId.getUuid();
            return result;
        }

        @Override
        protected CommandId fromString(String str) {
            var result = CommandId.of(str);
            return result;
        }
    }
}
