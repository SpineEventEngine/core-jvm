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

import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.server.event.React;
import io.spine.testing.server.blackbox.BbReport;
import io.spine.testing.server.blackbox.BbReportId;
import io.spine.testing.server.blackbox.command.BbCreateReport;
import io.spine.testing.server.blackbox.event.BbReportCreated;
import io.spine.testing.server.blackbox.event.BbTaskAdded;
import io.spine.testing.server.blackbox.event.BbTaskAddedToReport;

final class BbReportAggregate extends Aggregate<BbReportId, BbReport, BbReport.Builder> {

    @Assign
    BbReportCreated handle(BbCreateReport command) {
        var event = BbReportCreated
                .newBuilder()
                .setReportId(command.getReportId())
                .addAllProjectId(command.getProjectIdList())
                .build();
        builder().setId(event.getReportId())
                 .addAllProjectId(event.getProjectIdList());
        return event;
    }

    @React
    BbTaskAddedToReport on(BbTaskAdded event) {
        var result = BbTaskAddedToReport
                .newBuilder()
                .setReportId(id())
                .setProjectId(event.getProjectId())
                .setTask(event.getTask())
                .build();
        builder().addTask(result.getTask());
        return result;
    }
}
