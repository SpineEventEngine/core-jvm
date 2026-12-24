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

import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.system.server.CreatePerson;
import io.spine.system.server.ExposePerson;
import io.spine.system.server.HidePerson;
import io.spine.system.server.Person;
import io.spine.system.server.PersonCreated;
import io.spine.system.server.PersonExposed;
import io.spine.system.server.PersonHidden;
import io.spine.system.server.PersonId;
import io.spine.system.server.PersonRenamed;
import io.spine.system.server.RenamePerson;
import io.spine.type.TypeName;

/**
 * Test aggregate on which to track history.
 */
public class PersonAggregate extends Aggregate<PersonId, Person, Person.Builder> {

    public static final TypeName TYPE = TypeName.of(Person.class);

    protected PersonAggregate(PersonId id) {
        super(id);
    }

    @Assign
    PersonCreated handle(CreatePerson command) {
        var event = PersonCreated
                .newBuilder()
                .setId(command.getId())
                .setName(command.getName())
                .build();
        builder().setId(event.getId())
                 .setName(event.getName());
        return event;
    }

    @Assign
    PersonHidden handle(HidePerson command) {
        var event = PersonHidden
                .newBuilder()
                .setId(command.getId())
                .build();
        setArchived(true);
        return event;
    }

    @Assign
    PersonExposed handle(ExposePerson command) {
        var event = PersonExposed
                .newBuilder()
                .setId(command.getId())
                .build();
        setArchived(false);
        return event;
    }

    @Assign
    PersonRenamed handle(RenamePerson command) {
        var event = PersonRenamed
                .newBuilder()
                .setId(command.getId())
                .setNewFirstName(command.getNewFirstName())
                .build();
        var builder = builder();
        var newName = builder.getName().toBuilder()
                .setGivenName(event.getNewFirstName())
                .build();
        builder.setName(newName);
        return event;
    }
}
