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

import com.google.common.collect.ImmutableSet;
import io.spine.server.dispatch.DispatchOutcome;
import io.spine.server.event.EventDispatcherDelegate;
import io.spine.server.type.EventClass;
import io.spine.server.type.EventEnvelope;
import io.spine.test.event.EvTeamCreated;

import static io.spine.server.dispatch.DispatchOutcomes.successfulOutcome;

public class DelegatingEventDispatcherTestEnv {

    /** Prevents instantiation of this utility class. */
    private DelegatingEventDispatcherTestEnv() {
    }

    /**
     * A delegate that dispatches {@link EvTeamCreated} events.
     */
    public static final class TeamCreatedDelegate implements EventDispatcherDelegate {

        @Override
        public ImmutableSet<EventClass> events() {
            return EventClass.setOf(EvTeamCreated.class);
        }

        @Override
        public DispatchOutcome dispatchEvent(EventEnvelope event) {
            return successfulOutcome(event);
        }
    }
}
