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

package io.spine.server.event.given.bus;

import io.spine.core.External;
import io.spine.core.Subscribe;
import io.spine.server.event.AbstractEventSubscriber;
import io.spine.test.event.EBTaskAdded;

/**
 * A subscriber that marks its event parameter with the deprecated {@link External @External}
 * annotation.
 */
@SuppressWarnings("deprecation") // Checks that the deprecated annotation has no effect.
public class EBExternalTaskAddedSubscriber extends AbstractEventSubscriber {

    @SuppressWarnings({"PublicField", "StaticNonFinalField"}) // making it available for inspection.
    public static EBTaskAdded taskAddedEvent = null;

    @SuppressWarnings("AssignmentToStaticFieldFromInstanceMethod")
    @Subscribe
    void on(@External EBTaskAdded message) {
        taskAddedEvent = message;
    }
}
