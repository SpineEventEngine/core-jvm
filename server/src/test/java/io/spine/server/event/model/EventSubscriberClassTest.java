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

package io.spine.server.event.model;

import io.spine.people.PersonName;
import io.spine.server.entity.model.StateClass;
import io.spine.server.event.model.given.classes.ConferenceProgram;
import io.spine.server.given.groups.Group;
import io.spine.server.given.groups.TestSubscriber;
import io.spine.server.given.organizations.Organization;
import io.spine.server.type.EventEnvelope;
import io.spine.test.event.model.Conference;
import io.spine.test.event.model.ConferenceAnnounced;
import io.spine.test.event.model.SpeakerJoined;
import io.spine.test.event.model.TalkSubmitted;
import io.spine.testing.server.TestEventFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.server.event.model.EventSubscriberClass.asEventSubscriberClass;
import static io.spine.testing.server.Assertions.assertEventClassesExactly;
import static io.spine.testing.server.model.ModelTests.getMethod;

@DisplayName("`EventSubscriberClass` should")
class EventSubscriberClassTest {

    private final EventSubscriberClass<?> subscriberClass =
            asEventSubscriberClass(ConferenceProgram.class);

    @Nested
    @DisplayName("provide classes of")
    class MessageClasses {

        @Test
        @DisplayName("events to which instances of this class subscribe")
        void events() {
            assertEventClassesExactly(subscriberClass.events(),
                                      ConferenceAnnounced.class,
                                      SpeakerJoined.class,
                                      TalkSubmitted.class);
        }

        @Test
        @DisplayName("no entity states, if instances subscribe only to events")
        void noStates() {
            assertThat(subscriberClass.states())
                    .isEmpty();
            assertThat(subscriberClass.subscribesToStates())
                    .isFalse();
        }

        @Test
        @DisplayName("entity states to which instances of this class subscribe")
        void states() {
            var stateSubscriberClass = asEventSubscriberClass(TestSubscriber.class);

            assertThat(stateSubscriberClass.states())
                    .containsExactly(StateClass.of(Group.class), StateClass.of(Organization.class));
            assertThat(stateSubscriberClass.subscribesToStates())
                    .isTrue();
        }
    }

    @Test
    @DisplayName("obtain methods subscribed to events")
    void subscribersOf() {
        var factory = TestEventFactory.newInstance(EventSubscriberClassTest.class);
        var event = factory.createEvent(
                SpeakerJoined.newBuilder()
                        .setConference(Conference.newBuilder().setName("Conference"))
                        .setSpeaker(PersonName.newBuilder().setGivenName("Homer"))
                        .build());
        var methods = subscriberClass.subscriberOf(EventEnvelope.of(event));
        assertThat(methods)
              .isPresent();
        assertThat(methods.get().rawMethod())
            .isEqualTo(getMethod(ConferenceProgram.class, "addSpeaker"));
    }
}
