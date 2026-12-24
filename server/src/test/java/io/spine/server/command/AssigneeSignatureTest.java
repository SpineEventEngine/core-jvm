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

package io.spine.server.command;

import io.spine.server.command.model.AssigneeSignature;
import io.spine.server.command.model.given.handler.InvalidAssignee;
import io.spine.server.command.model.given.handler.ValidAssignee;
import io.spine.server.model.ReceptorSignatureTest;
import org.junit.jupiter.api.DisplayName;

import java.lang.reflect.Method;
import java.util.stream.Stream;

@DisplayName("`AssigneeSignature` should")
class AssigneeSignatureTest extends ReceptorSignatureTest<AssigneeSignature> {

    @Override
    protected Stream<Method> validMethods() {
        return methodsAnnotatedWith(Assign.class, ValidAssignee.class).stream();
    }

    @Override
    protected Stream<Method> invalidMethods() {
        return methodsAnnotatedWith(Assign.class, InvalidAssignee.class).stream();
    }

    @Override
    protected AssigneeSignature signature() {
        return new AssigneeSignature();
    }
}
