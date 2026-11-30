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

import com.google.common.collect.ImmutableSet;
import io.spine.server.dispatch.DispatchOutcome;
import io.spine.server.event.EventDispatcher;
import io.spine.server.type.EventClass;
import io.spine.server.type.EventEnvelope;
import io.spine.test.event.ProjectCreated;

import static io.spine.server.dispatch.DispatchOutcomes.successfulOutcome;

/**
 * A simple dispatcher class, which only dispatch and does not have own event
 * subscribing methods.
 */
public class BareDispatcher implements EventDispatcher {

    private boolean dispatchCalled = false;

    @Override
    public ImmutableSet<EventClass> messageClasses() {
        return ImmutableSet.of(EventClass.from(ProjectCreated.class));
    }

    @Override
    public boolean takesEventsOfOtherContexts() {
        return false;
    }

    @Override
    public DispatchOutcome dispatch(EventEnvelope event) {
        dispatchCalled = true;
        return successfulOutcome(event);
    }

    public boolean isDispatchCalled() {
        return dispatchCalled;
    }
}
