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

package io.spine.server.event.given;

import io.spine.core.EventContext;
import io.spine.core.Subscribe;
import io.spine.server.event.AbstractEventSubscriber;
import io.spine.test.event.FailRequested;
import io.spine.test.event.ProjectCreated;
import io.spine.test.event.ProjectStarted;
import io.spine.test.event.TaskAdded;

public final class EventSubscriberTestEnv {

    /** Prevents instantiation of this utility class. */
    private EventSubscriberTestEnv() {
    }

    /** The subscriber that throws exception from the subscriber method. */
    public static class FailingSubscriber extends AbstractEventSubscriber {

        private boolean methodCalled = false;

        @Subscribe
        void on(FailRequested message, EventContext context) {
            methodCalled = true;
            if (!message.getShouldFail()) {
                throw new UnsupportedOperationException("Do not want false messages!");
            }
        }

        @Subscribe
        void on(ProjectCreated message) {
            // Do nothing. Just expose the method.
        }

        @Subscribe
        void on(ProjectStarted message) {
            // Do nothing. Just expose the method.
        }

        @Subscribe
        void on(TaskAdded message) {
            // Do nothing. Just expose the method.
        }

        public boolean isMethodCalled() {
            return this.methodCalled;
        }
    }
}
