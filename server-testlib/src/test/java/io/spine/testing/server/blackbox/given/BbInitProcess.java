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

package io.spine.testing.server.blackbox.given;

import io.spine.server.command.Assign;
import io.spine.server.command.Command;
import io.spine.server.procman.ProcessManager;
import io.spine.server.tuple.Pair;
import io.spine.testing.server.blackbox.BbInit;
import io.spine.testing.server.blackbox.BbProjectId;
import io.spine.testing.server.blackbox.command.BbAssignScrumMaster;
import io.spine.testing.server.blackbox.command.BbAssignTeam;
import io.spine.testing.server.blackbox.command.BbFinalizeProject;
import io.spine.testing.server.blackbox.command.BbInitProject;
import io.spine.testing.server.blackbox.event.BbProjectDone;
import io.spine.testing.server.blackbox.event.BbProjectInitialized;
import io.spine.testing.server.blackbox.event.BbScrumMasterAssigned;
import io.spine.testing.server.blackbox.event.BbTeamAssigned;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * Test environment process manager for testing
 * {@link io.spine.testing.server.entity.EntitySubject}.
 */
public final class BbInitProcess extends ProcessManager<BbProjectId, BbInit, BbInit.Builder> {

    BbInitProcess(BbProjectId id) {
        super(id);
    }

    @Command
    Pair<BbAssignTeam, Optional<BbAssignScrumMaster>> on(BbInitProject cmd) {
        builder().setId(cmd.getProjectId());
        var assignTeam = BbAssignTeam.newBuilder()
                .setProjectId(cmd.getProjectId())
                .addAllMember(cmd.getMemberList())
                .build();
        @Nullable BbAssignScrumMaster assignScrumMaster =
                cmd.hasScrumMaster()
                ? BbAssignScrumMaster
                        .newBuilder()
                        .setProjectId(cmd.getProjectId())
                        .setScrumMaster(cmd.getScrumMaster())
                        .build()
                : null;
        return Pair.withNullable(assignTeam, assignScrumMaster);
    }

    @Command
    BbFinalizeProject on(BbProjectDone event) {
        var cmd = BbFinalizeProject.newBuilder()
                .setProjectId(event.getId())
                .build();
        return cmd;
    }

    @Assign
    Pair<BbTeamAssigned, BbProjectInitialized> on(BbAssignTeam cmd) {
        builder()
                .setId(cmd.getProjectId())
                .setInitialized(true);
        setDeleted(true);
        return Pair.of(
                BbTeamAssigned.newBuilder()
                        .setProjectId(cmd.getProjectId())
                        .addAllMember(cmd.getMemberList())
                        .build(),
                BbProjectInitialized.newBuilder()
                        .setProjectId(cmd.getProjectId())
                        .build()
        );
    }

    @Assign
    BbScrumMasterAssigned on(BbAssignScrumMaster cmd) {
        return BbScrumMasterAssigned.newBuilder()
                .setProjectId(cmd.getProjectId())
                .setScrumMaster(cmd.getScrumMaster())
                .build();
    }
}
