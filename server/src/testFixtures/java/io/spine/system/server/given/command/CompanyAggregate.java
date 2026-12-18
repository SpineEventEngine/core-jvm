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

package io.spine.system.server.given.command;

import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.system.server.Company;
import io.spine.system.server.CompanyEstablished;
import io.spine.system.server.CompanyId;
import io.spine.system.server.CompanyNameAlreadyTaken;
import io.spine.system.server.EstablishCompany;
import io.spine.type.TypeName;

/**
 * An aggregate handling company-related commands.
 */
public class CompanyAggregate extends Aggregate<CompanyId, Company, Company.Builder> {

    public static final TypeName TYPE = TypeName.of(Company.class);
    public static final String TAKEN_NAME = "NameIsTaken!";

    @Assign
    CompanyEstablished handle(EstablishCompany command) throws CompanyNameAlreadyTaken {
        if (TAKEN_NAME.equals(command.getFinalName())) {
            throw CompanyNameAlreadyTaken
                    .newBuilder()
                    .setId(id())
                    .setTakenName(TAKEN_NAME)
                    .build();
        }
        var event = CompanyEstablished
                .newBuilder()
                .setId(command.getId())
                .setName(command.getFinalName())
                .build();
        builder().setId(event.getId())
                 .setName(event.getName());
        return event;
    }
}
