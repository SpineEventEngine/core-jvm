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

package io.spine.server.command.model.given.handler;

import io.spine.annotation.VisibleForTesting;
import io.spine.base.EventMessage;
import io.spine.server.command.Assign;
import io.spine.test.reflect.command.RefCreateProject;

import java.util.List;

import static com.google.common.collect.Lists.newLinkedList;
import static io.spine.server.model.given.Given.EventMessage.projectCreated;

/**
 * Provides a method that accepts one parameter and returns a list of messages.
 */
public final class ValidAssigneeOneParamReturnsList extends TestCommandAssignee {

    @Assign
    @VisibleForTesting
    public List<EventMessage> handleTest(RefCreateProject cmd) {
        addHandledCommand(cmd);
        List<EventMessage> result = newLinkedList();
        result.add(projectCreated(cmd.getProjectId()));
        return result;
    }
}
