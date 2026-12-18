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
import io.spine.server.model.HandlerFieldFilterClashError;
import io.spine.server.projection.Projection;
import io.spine.server.projection.given.SavedString;
import io.spine.test.projection.event.PairImported;

import static io.spine.testing.Testing.halt;

/**
 * This is invalid projection class because it uses different fields for
 * filtering event subscribers.
 */
@SuppressWarnings(HandlerFieldFilterClashError.SUPPRESSION_ID) // Tests check the runtime error.
public final class DifferentFieldSubscription
        extends Projection<String, SavedString, SavedString.Builder> {

    private DifferentFieldSubscription(String id) {
        super(id);
    }

    @Subscribe
    void onInt(@Where(field = "integer", equals = "42") PairImported event) {
        halt();
    }

    @Subscribe
    void onString(@Where(field = "str", equals = "42") PairImported event) {
        halt();
    }
}
