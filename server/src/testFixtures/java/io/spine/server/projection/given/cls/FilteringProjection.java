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
import io.spine.server.projection.Projection;
import io.spine.server.projection.given.SavedString;
import io.spine.test.projection.event.StringImported;

/**
 * The projection class that is subscribed to events that are filtered by their field values.
 *
 * @see io.spine.server.projection.model.ProjectionClassTest.FilteringSubscription
 */
public final class FilteringProjection
        extends Projection<String, SavedString, SavedString.Builder> {

    private static final String VALUE_FIELD_PATH = "value";

    public static final String SET_A = "SET A";
    public static final String SET_B = "SET B";

    public static final String VALUE_A = "A";
    public static final String VALUE_B = "B";

    private FilteringProjection(String id) {
        super(id);
    }

    /** This method does not use the value passed in the event. */
    @Subscribe
    void onReserved(@Where(field = VALUE_FIELD_PATH, equals = SET_A) StringImported event) {
        builder().setValue(VALUE_A);
    }

    /** This method does not use the value passed in the event either. */
    @Subscribe
    void onSecret(@Where(field = VALUE_FIELD_PATH, equals = SET_B) StringImported event) {
        builder().setValue(VALUE_B);
    }

    /** This method uses the value passed in the event. */
    @Subscribe
    void on(StringImported event) {
        builder().setValue(event.getValue());
    }
}
