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

package io.spine.server.procman.given.pm;

import io.spine.base.CommandMessage;
import io.spine.base.Identifier;
import io.spine.server.commandbus.Given;
import io.spine.server.entity.rejection.EntityAlreadyArchived;
import io.spine.server.type.EventEnvelope;
import io.spine.test.procman.command.PmAddTask;
import io.spine.test.procman.command.PmCancelIteration;
import io.spine.test.procman.command.PmCreateProject;
import io.spine.test.procman.command.PmStartProject;
import io.spine.test.procman.command.PmThrowEntityAlreadyArchived;
import io.spine.test.procman.command.PmThrowRuntimeException;
import io.spine.test.procman.event.PmIterationPlanned;
import io.spine.test.procman.event.PmOwnerChanged;
import io.spine.test.procman.quiz.PmQuizId;
import io.spine.test.procman.quiz.event.PmQuizStarted;

import static io.spine.server.event.RejectionFactory.reject;
import static io.spine.server.procman.given.pm.LastSignalMemo.ID;
import static io.spine.testdata.Sample.messageOfType;

/**
 * Factory of messages to be sent to the Process Manager.
 */
public final class GivenMessages {

    private GivenMessages() {
    }

    public static PmCreateProject createProject() {
        return PmCreateProject.newBuilder()
                .setProjectId(ID)
                .build();
    }

    public static PmStartProject startProject() {
        return PmStartProject.newBuilder()
                .setProjectId(ID)
                .build();
    }

    public static PmAddTask addTask() {
        return PmAddTask.newBuilder()
                .setProjectId(ID)
                .build();
    }

    public static PmCancelIteration cancelIteration() {
        return PmCancelIteration.newBuilder()
                .setProjectId(ID)
                .build();
    }

    public static PmIterationPlanned iterationPlanned(boolean budgetAllocated) {
        return PmIterationPlanned.newBuilder()
                .setProjectId(ID)
                .setBudgetAllocated(budgetAllocated)
                .build();
    }

    public static EventEnvelope
    entityAlreadyArchived(Class<? extends CommandMessage> commandClass) {
        var id = Identifier.pack(LastSignalMemo.class.getName());
        var command = Given.ACommand.withMessage(messageOfType(commandClass));
        var throwable = EntityAlreadyArchived.newBuilder()
                .setEntityId(id)
                .build();
        var rejection = reject(command, throwable);
        var result = EventEnvelope.of(rejection);
        return result;
    }

    public static PmOwnerChanged ownerChanged() {
        return PmOwnerChanged.newBuilder()
                .setProjectId(ID)
                .build();
    }

    public static PmQuizStarted quizStarted() {
        return PmQuizStarted.newBuilder()
                .setQuiz(messageOfType(PmQuizId.class))
                .build();
    }

    public static PmThrowEntityAlreadyArchived throwEntityAlreadyArchived() {
        return PmThrowEntityAlreadyArchived.newBuilder()
                .setProjectId(ID)
                .build();
    }

    public static PmThrowRuntimeException throwRuntimeException() {
        return PmThrowRuntimeException.newBuilder()
                .setProjectId(ID)
                .build();
    }
}
