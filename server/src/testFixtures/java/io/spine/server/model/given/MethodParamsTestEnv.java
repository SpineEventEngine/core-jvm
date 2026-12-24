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

package io.spine.server.model.given;

import com.google.errorprone.annotations.Immutable;
import com.google.protobuf.Any;
import com.google.protobuf.Empty;
import com.google.protobuf.Int32Value;
import io.spine.base.CommandMessage;
import io.spine.core.CommandContext;
import io.spine.core.UserId;
import io.spine.server.model.ExtractedArguments;
import io.spine.server.model.MethodParams;
import io.spine.server.model.ParameterSpec;
import io.spine.server.type.CommandEnvelope;
import io.spine.test.model.ModCreateProject;

import java.lang.reflect.Method;
import java.util.Arrays;

import static io.spine.server.model.TypeMatcher.classImplementing;
import static io.spine.server.model.TypeMatcher.exactly;
import static io.spine.util.Exceptions.newIllegalStateException;

/**
 * The test environment for {@link io.spine.server.model.declare.MethodParamsTest MethodParamsTest}
 * class.
 */
public class MethodParamsTestEnv {

    public static Method singleParamCommand() {
        return findMethod("singleParam");
    }

    public static Method twoParamCommandAndCtx() {
        return findMethod("twoParam");
    }

    public static Method fiveParamMethodStringAnyEmptyInt32UserId() {
        return findMethod("fiveParam");
    }

    @SuppressWarnings("unused") // Reflective access.
    public void singleParam(ModCreateProject command) {
    }

    @SuppressWarnings("unused") // Reflective access.
    public void twoParam(ModCreateProject command, CommandContext context) {
    }

    @SuppressWarnings("unused") // Reflective access.
    public void fiveParam(String eurasia,
                          Any australia,
                          Empty antractida,
                          Int32Value northAmerica,
                          UserId southAmerica) {
    }

    private static Method findMethod(String methodName) {
        var method = Arrays.stream(MethodParamsTestEnv.class.getDeclaredMethods())
                .filter(m -> m.getName().equals(methodName))
                .findFirst();
        if (method.isEmpty()) {
            throw newIllegalStateException("Test method `%s` is missing.", methodName);
        }
        return method.get();
    }

    @Immutable
    public enum ScheduleCommandParamSpec implements ParameterSpec<CommandEnvelope> {

        MESSAGE_AND_CONTEXT {
            @Override
            public boolean matches(MethodParams params) {
                return params.match(classImplementing(CommandMessage.class),
                                    exactly(CommandContext.class));
            }

            @Override
            public ExtractedArguments extractArguments(CommandEnvelope envelope) {
                return ExtractedArguments.ofTwo(envelope.message(), envelope.context());
            }
        }
    }
}
