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
import io.spine.server.projection.Projection;
import io.spine.server.projection.given.SavedString;
import io.spine.test.projection.event.Int32Imported;
import io.spine.test.projection.event.StringImported;

/**
 * This projection accumulates data from the passed events to its state,
 * separating data enclosed with braces with plus sign and new lines.
 */
public final class Calcumulator extends Projection<String, SavedString, SavedString.Builder> {

    private Calcumulator(String id) {
        super(id);
    }

    @Subscribe
    void on(StringImported event) {
        var newState = createNewState("stringState", event.getValue());
        builder().mergeFrom(newState);
    }

    @Subscribe
    void on(Int32Imported event) {
        var newState = createNewState("integerState",
                                      String.valueOf(event.getValue()));
        builder().mergeFrom(newState);
    }

    private SavedString createNewState(String type, String value) {
        // Get the current state within the transaction.
        var currentState = builder().buildPartial().getValue();
        var result = currentState + (currentState.length() > 0 ? " + " : "") +
                type + '(' + value + ')' + System.lineSeparator();
        return SavedString.newBuilder()
                .setValue(result)
                .build();
    }
}
