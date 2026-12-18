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

package io.spine.server.model.given.method;

import com.google.errorprone.annotations.Immutable;
import com.google.protobuf.Message;
import io.spine.core.EventContext;
import io.spine.server.model.ExtractedArguments;
import io.spine.server.model.MethodParams;
import io.spine.server.model.ParameterSpec;
import io.spine.server.type.EventEnvelope;

import static io.spine.server.model.TypeMatcher.classImplementing;
import static io.spine.server.model.TypeMatcher.exactly;

@Immutable
public enum TwoParamSpec implements ParameterSpec<EventEnvelope> {

    INSTANCE;

    @Override
    public boolean matches(MethodParams params) {
        return params.match(classImplementing(Message.class), exactly(EventContext.class));
    }

    @Override
    public ExtractedArguments extractArguments(EventEnvelope envelope) {
        return ExtractedArguments.ofTwo(envelope.message(), envelope.context());
    }
}
