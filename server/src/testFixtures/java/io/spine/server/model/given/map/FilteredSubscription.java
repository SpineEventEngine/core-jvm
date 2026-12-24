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

package io.spine.server.model.given.map;

import io.spine.core.Subscribe;
import io.spine.core.Where;
import io.spine.server.projection.Projection;
import io.spine.server.projection.given.SavedString;
import io.spine.test.projection.event.Int32Imported;

import static io.spine.testing.Testing.halt;

/**
 * Valid projection class that filters events by values.
 */
public final class FilteredSubscription
        extends Projection<String, SavedString, SavedString.Builder> {

    private static final String VALUE_FIELD_PATH = "value";

    private FilteredSubscription(String id) {
        super(id);
    }

    @Subscribe
    void only100(@Where(field = VALUE_FIELD_PATH, equals = "100") Int32Imported event) {
        halt();
    }

    @Subscribe
    void only500(@Where(field = VALUE_FIELD_PATH, equals = "500") Int32Imported event) {
        halt();
    }
}
