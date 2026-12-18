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

package io.spine.server.model.given.result;

import io.spine.server.event.AbstractEventReactor;
import io.spine.server.event.React;
import io.spine.server.model.DeprecatedResultError;
import io.spine.test.procman.event.PmProjectCreated;

/**
 * An event reactor in Java which returns the deprecated {@code Nothing}.
 *
 * <p>The class is in Java, so that the error calls the receptor a method.
 */
@SuppressWarnings("deprecation") // Tests check the runtime error.
public final class JavaNothingReactor extends AbstractEventReactor {

    @SuppressWarnings(DeprecatedResultError.SUPPRESSION_ID) // Tests check the runtime error.
    @React
    io.spine.server.model.Nothing on(PmProjectCreated event) {
        return io.spine.server.model.Nothing.getDefaultInstance();
    }
}
