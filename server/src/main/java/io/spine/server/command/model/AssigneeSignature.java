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

import io.spine.server.model.ParameterSpec;
import io.spine.server.model.ReceptorRules;
import io.spine.server.type.CommandEnvelope;

import java.lang.reflect.Method;

/**
 * The signature of {@link AssigneeReceptor}.
 */
public final class AssigneeSignature extends CommandAcceptingSignature<AssigneeReceptor> {

    public AssigneeSignature() {
        super(ReceptorRules.ASSIGN);
    }

    @Override
    public AssigneeReceptor create(Method method, ParameterSpec<CommandEnvelope> params) {
        return new AssigneeReceptor(method, params);
    }
}
