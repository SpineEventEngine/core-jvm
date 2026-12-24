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

package io.spine.server.aggregate.given.repo;

import io.spine.base.CommandMessage;
import io.spine.server.aggregate.AggregateRepository;
import io.spine.server.entity.given.Given;
import io.spine.server.type.CommandEnvelope;
import io.spine.test.aggregate.AggProject;
import io.spine.test.aggregate.ProjectId;
import io.spine.test.aggregate.command.AggAddTask;
import io.spine.test.aggregate.command.AggCreateProject;
import io.spine.test.aggregate.command.AggStartProject;
import io.spine.testdata.Sample;

import static io.spine.server.aggregate.given.dispatch.AggregateMessageDispatcher.dispatchCommand;
import static io.spine.server.aggregate.given.repo.AggregateRepositoryTestEnv.requestFactory;
import static io.spine.testdata.Sample.builderForType;

/**
 * Utility factory for test aggregates.
 **/
public class GivenAggregate {

    private final AggregateRepository<ProjectId, ProjectAggregate, AggProject> repository;

    public GivenAggregate(AggregateRepository<ProjectId, ProjectAggregate, AggProject> repository) {
        this.repository = repository;
    }

    public ProjectAggregate withUncommittedEvents(ProjectId id) {
        var givenProject =
                Given.aggregateOfClass(ProjectAggregate.class)
                     .withId(id)
                     .build();

        AggCreateProject.Builder createProject = builderForType(AggCreateProject.class);
        createProject.setProjectId(id);
        AggAddTask.Builder addTask = builderForType(AggAddTask.class);
        addTask.setProjectId(id);
        AggStartProject.Builder startProject = builderForType(AggStartProject.class);
        startProject.setProjectId(id);

        new ToProject(givenProject)
                .dispatch(createProject.build())
                .dispatch(addTask.build())
                .dispatch(startProject.build());
        return givenProject;
    }

    /**
     * Method object that simplifies dispatching of commands to {@link ProjectAggregate} instances.
     */
    private final class ToProject {

        private final ProjectAggregate aggregate;

        private ToProject(ProjectAggregate aggregate) {
            this.aggregate = aggregate;
        }

        private ToProject dispatch(CommandMessage commandMessage) {
            dispatchCommand(aggregate, repository, env(commandMessage));
            return this;
        }

        /** Generates a command for the passed message and wraps it into the envelope. */
        private CommandEnvelope env(CommandMessage commandMessage) {
            return CommandEnvelope.of(requestFactory().command()
                                                      .create(commandMessage));
        }
    }
}
