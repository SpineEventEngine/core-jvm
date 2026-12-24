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

package io.spine.server.projection.given.cls;

import io.spine.core.Subscribe;
import io.spine.core.Where;
import io.spine.server.model.DuplicateReceptorError;
import io.spine.server.projection.Projection;
import io.spine.server.projection.given.SavedString;
import io.spine.test.projection.event.Int32Imported;

import static io.spine.testing.Testing.halt;

/**
 * This projection class is not valid because values used in the filtering subscriber
 * annotations evaluate to the same field value (even though that the string values are different).
 */
@SuppressWarnings(DuplicateReceptorError.SUPPRESSION_ID) // Tests check the runtime error.
public final class DuplicateValueSubscription
        extends Projection<String, SavedString, SavedString.Builder> {

    private static final String VALUE_FIELD_PATH = "value";

    private DuplicateValueSubscription(String id) {
        super(id);
    }

    @Subscribe
    void onString1(@Where(field = VALUE_FIELD_PATH, equals = "1") Int32Imported event) {
        halt();
    }

    @Subscribe
    void onStringOne(@Where(field = VALUE_FIELD_PATH, equals = "+1") Int32Imported event) {
        halt();
    }
}
