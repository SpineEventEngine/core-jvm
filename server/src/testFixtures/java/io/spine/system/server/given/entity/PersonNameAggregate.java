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
import io.spine.server.event.NoReaction;
import io.spine.server.event.React;
import io.spine.system.server.CreatePersonName;
import io.spine.system.server.PersonFirstName;
import io.spine.system.server.PersonId;
import io.spine.system.server.PersonNameCreated;
import io.spine.system.server.PersonRenamed;
import io.spine.type.TypeName;

/**
 * An aggregate that handles a person first name.
 */
public class PersonNameAggregate
        extends Aggregate<PersonId, PersonFirstName, PersonFirstName.Builder> {

    public static final TypeName TYPE = TypeName.of(PersonFirstName.class);

    protected PersonNameAggregate(PersonId id) {
        super(id);
    }

    @React
    NoReaction reactOn(PersonRenamed event) {
        return noReaction();
    }

    @Assign
    PersonNameCreated handle(CreatePersonName command) {
        var event = PersonNameCreated
                .newBuilder()
                .setId(command.getId())
                .setFirstName(command.getFirstName())
                .build();
        builder().setId(event.getId())
                 .setFirstName(event.getFirstName());
        return event;
    }
}
