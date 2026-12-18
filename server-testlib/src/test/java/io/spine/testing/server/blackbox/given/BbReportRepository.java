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

import io.spine.server.aggregate.AggregateRepository;
import io.spine.server.entity.AbstractEntity;
import io.spine.server.route.EventRouting;
import io.spine.testing.server.blackbox.BbProjectId;
import io.spine.testing.server.blackbox.BbReport;
import io.spine.testing.server.blackbox.BbReportId;
import io.spine.testing.server.blackbox.event.BbTaskAdded;

import java.util.List;
import java.util.Set;

import static com.google.common.collect.Lists.newArrayList;
import static java.util.stream.Collectors.toSet;

/**
 * A Report repository routing the {@link BbTaskAdded Task Added} events to all
 * reports containing for the corresponding project.
 */
public final class BbReportRepository
        extends AggregateRepository<BbReportId, BbReportAggregate, BbReport> {

    private final List<BbReportAggregate> aggregates = newArrayList();

    @Override
    protected void setupEventRouting(EventRouting<BbReportId> routing) {
        super.setupEventRouting(routing);
        routing.route(BbTaskAdded.class,
                (event, context) -> getReportsContainingProject(event.getProjectId()));
    }

    @Override
    public BbReportAggregate create(BbReportId id) {
        var aggregate = super.create(id);
        aggregates.add(aggregate);
        return aggregate;
    }

    private Set<BbReportId> getReportsContainingProject(BbProjectId projectId) {
        return aggregates.stream()
                .filter(report -> reportContainsProject(report, projectId))
                .map(AbstractEntity::id)
                .collect(toSet());
    }

    private static boolean reportContainsProject(BbReportAggregate report, BbProjectId projectId) {
        return report.state()
                     .getProjectIdList()
                     .contains(projectId);
    }
}
