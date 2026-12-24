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

package io.spine.server.command;

import com.google.common.collect.Lists;
import com.google.protobuf.Message;
import io.spine.core.Command;
import io.spine.core.CommandContext;
import io.spine.server.type.CommandEnvelope;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Test utility for keeping the history of command messages and their contexts
 * handled by an aggregate.
 */
public final class CommandHistory {

    private final List<Message> messages = Lists.newArrayList();
    private final List<CommandContext> contexts = Lists.newArrayList();

    public void add(Message message, CommandContext context) {
        messages.add(message);
        contexts.add(context);
    }

    public void add(CommandEnvelope e) {
        add(e.message(), e.context());
    }

    public boolean contains(Command command) {
        Message message = command.enclosedMessage();

        if (messages.contains(message)) {
            var messageIndex = messages.indexOf(message);
            var actualContext = command.context();
            var storedContext = contexts.get(messageIndex);
            return actualContext.equals(storedContext);
        }

        return false;
    }

    public boolean contains(Class<? extends Message> commandClass) {
        return messages.stream()
                       .anyMatch( (m) -> commandClass.equals(m.getClass()));
    }

    public void clear() {
        messages.clear();
        contexts.clear();
    }

    public void assertHandled(Command expected) {
        var cmdName = expected.enclosedMessage()
                              .getClass()
                              .getName();
        assertTrue(contains(expected), "Expected but wasn't handled, command: " + cmdName);
    }
}
