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

import com.google.common.collect.ImmutableSet;
import com.google.protobuf.Any;
import com.google.protobuf.Message;
import io.spine.base.CommandMessage;
import io.spine.core.Command;
import io.spine.core.Commands;
import io.spine.type.MessageClass;
import io.spine.type.TypeName;

import java.io.Serial;
import java.util.Arrays;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * A value object for class type references.
 */
public final class CommandClass extends MessageClass<CommandMessage> {

    @Serial
    private static final long serialVersionUID = 0L;

    private CommandClass(Class<? extends CommandMessage> value) {
        super(value);
    }

    private CommandClass(Class<? extends CommandMessage> value, TypeName typeName) {
        super(value, typeName);
    }

    /**
     * Creates a new instance for the passed class value.
     *
     * @param value class reference
     * @return new instance
     */
    public static CommandClass from(Class<? extends CommandMessage> value) {
        return new CommandClass(checkNotNull(value));
    }

    /**
     * Creates a new instance for the class of the passed command.
     *
     * <p>If an instance of {@link Command} is passed to this method, the enclosing command message
     * will be un-wrapped to determine the class of the command.
     *
     * <p>If an instance of {@link Any} is passed, it will be unpacked, and the class of the wrapped
     * message will be used.
     *
     * @param commandOrMessage a command for which to get the class
     * @return new instance
     */
    public static CommandClass of(Message commandOrMessage) {
        var commandMessage = Commands.ensureMessage(commandOrMessage);
        return new CommandClass(commandMessage.getClass(), TypeName.of(commandMessage));
    }

    /**
     * Creates a set of {@code CommandClass} from the passed set.
     */
    public static ImmutableSet<CommandClass> setOf(Iterable<Class<? extends CommandMessage>> classes) {
        ImmutableSet.Builder<CommandClass> builder = ImmutableSet.builder();
        for (var cls : classes) {
            builder.add(from(cls));
        }
        return builder.build();
    }

    /**
     * Creates a set of {@code CommandClass} from the passed classes.
     */
    @SafeVarargs
    public static ImmutableSet<CommandClass> setOf(Class<? extends CommandMessage>... classes) {
        return setOf(Arrays.asList(classes));
    }
}
