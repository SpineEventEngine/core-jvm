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

package io.spine.server.command.model;

import io.spine.server.command.Command;
import io.spine.server.command.model.given.commander.InvalidCommander;
import io.spine.server.command.model.given.commander.ValidCommander;
import io.spine.server.model.ReceptorSignatureTest;
import org.junit.jupiter.api.DisplayName;

import java.lang.reflect.Method;
import java.util.stream.Stream;

@DisplayName("`CommandSubstituteSignature` should")
class CommandSubstituteSignatureTest extends ReceptorSignatureTest<CommandSubstituteSignature> {

    @Override
    protected Stream<Method> validMethods() {
        return methodsAnnotatedWith(Command.class, ValidCommander.class).stream();
    }

    @Override
    protected Stream<Method> invalidMethods() {
        return methodsAnnotatedWith(Command.class, InvalidCommander.class).stream();
    }

    @Override
    protected CommandSubstituteSignature signature() {
        return new CommandSubstituteSignature();
    }
}
