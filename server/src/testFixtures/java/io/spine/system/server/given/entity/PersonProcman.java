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

package io.spine.system.server.given.entity;

import io.spine.server.command.Assign;
import io.spine.server.event.NoReaction;
import io.spine.server.event.React;
import io.spine.server.procman.ProcessManager;
import io.spine.system.server.CompletePersonCreation;
import io.spine.system.server.PersonCreation;
import io.spine.system.server.PersonCreationCompleted;
import io.spine.system.server.PersonCreationStarted;
import io.spine.system.server.PersonId;
import io.spine.system.server.PersonNameCreated;
import io.spine.system.server.StartPersonCreation;
import io.spine.type.TypeName;

/**
 * A process manager that handles person creation.
 */
public final class PersonProcman
        extends ProcessManager<PersonId, PersonCreation, PersonCreation.Builder> {

    public static final TypeName TYPE = TypeName.of(PersonCreation.class);

    PersonProcman(PersonId id) {
        super(id);
    }

    @Assign
    PersonCreationStarted handle(StartPersonCreation command) {
        builder().setId(command.getId());
        return PersonCreationStarted
                .newBuilder()
                .setId(command.getId())
                .build();
    }

    @Assign
    PersonCreationCompleted handle(CompletePersonCreation command) {
        builder().setId(command.getId())
                 .setCreated(true);
        return PersonCreationCompleted
                .newBuilder()
                .setId(command.getId())
                .build();
    }

    @React
    NoReaction reactOn(PersonNameCreated event) {
        builder().setId(event.getId())
                 .setCreated(true);
        return noReaction();
    }
}
