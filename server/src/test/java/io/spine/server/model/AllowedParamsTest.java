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

package io.spine.server.model;

import io.spine.server.model.given.MethodParamsTestEnv.ScheduleCommandParamSpec;
import io.spine.server.type.CommandEnvelope;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.server.model.given.MethodParamsTestEnv.singleParamCommand;
import static io.spine.server.model.given.MethodParamsTestEnv.twoParamCommandAndCtx;

@DisplayName("`AllowedParams` should")
class AllowedParamsTest {

    private static final AllowedParams<CommandEnvelope> PARAMS =
            new AllowedParams<>(ScheduleCommandParamSpec.values());
    @Test
    @DisplayName("find a matching signature for the method among the predefined set of values")
    void findMatchingSignature() {
        Optional<?> matching = PARAMS.findMatching(twoParamCommandAndCtx());

        assertThat(matching).hasValue(ScheduleCommandParamSpec.MESSAGE_AND_CONTEXT);
    }

    @Test
    @DisplayName("return `Optional.empty()` if there is no matching signature")
    void returnOptionalEmptyIfNoSignatureMatch() {
        Optional<?> matching = PARAMS.findMatching(singleParamCommand());
        assertThat(matching).isEmpty();
    }
}
