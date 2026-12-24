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

import io.spine.core.CommandContext;
import io.spine.server.command.Assign;
import io.spine.server.command.Command;
import io.spine.server.procman.ProcessManager;
import io.spine.system.server.CompanyEstablishing;
import io.spine.system.server.CompanyEstablishingStarted;
import io.spine.system.server.CompanyId;
import io.spine.system.server.CompanyNameRethought;
import io.spine.system.server.EstablishCompany;
import io.spine.system.server.FinalizeCompanyName;
import io.spine.system.server.ProposeCompanyName;
import io.spine.system.server.StartCompanyEstablishing;
import io.spine.type.TypeName;

import static com.google.common.base.Preconditions.checkArgument;

/**
 * A process manager handling company name resolution.
 */
public class CompanyNameProcman
        extends ProcessManager<CompanyId, CompanyEstablishing, CompanyEstablishing.Builder> {

    private CompanyNameProcman(CompanyId id) {
        super(id);
    }

    public static final TypeName TYPE = TypeName.of(CompanyEstablishing.class);
    public static final String FAULTY_NAME = "This name is exceptionally faulty";

    @Assign
    CompanyEstablishingStarted handle(StartCompanyEstablishing command) {
        builder().setId(command.getId());

        return CompanyEstablishingStarted.newBuilder()
                .setId(command.getId())
                .build();
    }

    @Assign
    CompanyNameRethought handle(ProposeCompanyName command) {
        var name = command.getName();
        checkArgument(!name.equals(FAULTY_NAME));
        builder().setProposedName(name);

        return CompanyNameRethought.newBuilder()
                .setId(command.getId())
                .setName(command.getName())
                .build();
    }

    @Command
    EstablishCompany transform(FinalizeCompanyName command, CommandContext context) {
        var name = builder().getProposedName();
        var establishCommand = EstablishCompany.newBuilder()
                .setId(builder().getId())
                .setFinalName(name)
                .build();
        return establishCommand;
    }
}
