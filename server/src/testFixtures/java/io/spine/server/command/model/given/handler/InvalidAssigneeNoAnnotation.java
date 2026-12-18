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

import io.spine.core.CommandContext;
import io.spine.test.reflect.command.RefCreateProject;
import io.spine.test.reflect.event.RefProjectCreated;

import static io.spine.server.model.given.Given.EventMessage.projectCreated;

/**
 * Provides a method that is not annotated.
 *
 * @implNote The "unused" warning is suppressed because the following. There are no calls to this
 * method since all handler methods are called indirectly. Regular handler methods have annotations
 * and IDEA is configured to ignore unused methods with those annotations.
 * Since the method does not have the annotation (which is the purpose of this test dummy class),
 * it is deemed unused. We suppress the annotation to avoid accidental removal of the method.
 */
@SuppressWarnings("unused") // See Javadoc
public class InvalidAssigneeNoAnnotation extends TestCommandAssignee {

    public RefProjectCreated handleTest(RefCreateProject cmd, CommandContext context) {
        return projectCreated(cmd.getProjectId());
    }
}
