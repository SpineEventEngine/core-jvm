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

import com.google.common.collect.ImmutableSet;
import com.google.protobuf.Message;
import io.spine.base.CommandMessage;
import io.spine.server.dispatch.DispatchOutcome;
import io.spine.server.type.CommandClass;
import io.spine.server.type.CommandEnvelope;

import static io.spine.server.dispatch.DispatchOutcomes.successfulOutcome;
import static io.spine.server.type.CommandClass.setOf;

/**
 * Utility class that remembers all commands issued by a commander class.
 */
public final class CommandInterceptor extends AbstractAssignee {

    private final ImmutableSet<CommandClass> intercept;
    private final CommandHistory history = new CommandHistory();

    @SafeVarargs
    CommandInterceptor(Class<? extends CommandMessage>... commandClasses) {
        super();
        this.intercept = setOf(commandClasses);
    }

    @Override
    public DispatchOutcome dispatch(CommandEnvelope envelope) {
        history.add(envelope);
        return successfulOutcome(envelope);
    }

    @Override
    public ImmutableSet<CommandClass> messageClasses() {
        return intercept;
    }

    public boolean contains(Class<? extends Message> commandClass) {
        return history.contains(commandClass);
    }
}
