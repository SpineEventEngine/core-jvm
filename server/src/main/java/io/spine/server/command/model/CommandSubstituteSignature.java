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

import io.spine.server.model.MethodParams;
import io.spine.server.model.ParameterSpec;
import io.spine.server.model.ReceptorRules;
import io.spine.server.type.CommandEnvelope;

import java.lang.reflect.Method;

/**
 * A signature of {@link CommandSubstituter}.
 */
public class CommandSubstituteSignature extends CommandAcceptingSignature<CommandSubstituter> {

    CommandSubstituteSignature() {
        super(ReceptorRules.COMMAND_SUBSTITUTE);
    }

    @Override
    public CommandSubstituter create(Method method, ParameterSpec<CommandEnvelope> params) {
        return new CommandSubstituter(method, params);
    }

    /**
     * {@inheritDoc}
     *
     * @implNote This method distinguishes
     * {@linkplain io.spine.server.command.Command Commander} methods one from another,
     * as they use the same annotation, but have a different parameter list.
     * It skips the methods whose first parameter
     * {@linkplain MethodParams#firstIsCommand(Method) is NOT} a {@code Command} message.
     */
    @SuppressWarnings({
            "PMD.SimplifyBooleanReturns" /* Keep this way for better readability. */,
            "UnnecessaryInheritDoc" /* IDEA bug. */
    })
    @Override
    protected boolean skipMethod(Method method) {
        var parentResult = !super.skipMethod(method);
        if (parentResult) {
            return !MethodParams.firstIsCommand(method);
        }
        return true;
    }
}
