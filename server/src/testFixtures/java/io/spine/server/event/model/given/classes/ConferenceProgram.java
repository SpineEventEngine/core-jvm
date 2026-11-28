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

package io.spine.server.event.model.given.classes;

import io.spine.core.Subscribe;
import io.spine.server.event.EventSubscriber;
import io.spine.test.event.model.ConferenceAnnounced;
import io.spine.test.event.model.SpeakerJoined;
import io.spine.test.event.model.TalkSubmitted;

/**
 * The test environment class for {@link io.spine.server.event.model.EventSubscriberClassTest}.
 *
 * <p>Normally, what this class does would be done by extending {@code Projection}. We do it here
 * this way so that we can expose and collect dispatch information for the purpose of tests.
 */
public class ConferenceProgram implements EventSubscriber {

    @Subscribe // Pretend this is an external event.
    void setConferenceDate(ConferenceAnnounced event) {
        // Do nothing.
    }

    @Subscribe
    void addSpeaker(SpeakerJoined event) {
        // Do nothing.
    }

    @Subscribe
    void addTalk(TalkSubmitted event) {
        // Do nothing.
    }
}
