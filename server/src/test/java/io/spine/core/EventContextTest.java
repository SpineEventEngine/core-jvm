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

package io.spine.core;

import com.google.protobuf.StringValue;
import io.spine.base.Identifier;
import io.spine.server.event.EventFactory;
import io.spine.server.type.CommandEnvelope;
import io.spine.server.type.given.GivenEvent;
import io.spine.testing.client.TestActorRequestFactory;
import io.spine.time.InstantConverter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.protobuf.AnyPacker.unpack;
import static io.spine.server.type.given.EventsTestEnv.event;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("`EventContext` should")
class EventContextTest {

    private static final TestActorRequestFactory requestFactory =
            new TestActorRequestFactory(EventsTest.class);

    private EventContext context;

    @BeforeEach
    void setUp() {
        var cmd = generate();
        var producerId = StringValue.of(getClass().getSimpleName());
        var eventFactory = EventFactory.on(cmd, Identifier.pack(producerId));
        var event = eventFactory.createEvent(GivenEvent.message(), null);
        context = event.context();
    }

    private static CommandEnvelope generate() {
        return CommandEnvelope.of(requestFactory.generateCommand());
    }

    @Nested
    @DisplayName("throw `IllegalStateException` when reading tenant ID")
    class ReportIllegalState {

        @Test
        @DisplayName("of the event without origin")
        void forEventWithoutOrigin() {
            var context = contextWithoutOrigin().build();
            var event = event(context);
            assertThrowsFor(event);
        }

        @SuppressWarnings("deprecation") // Required for backward compatibility.
        @Test
        @DisplayName("of the event whose event context has no origin")
        void forEventContextWithoutOrigin() {
            var context = contextWithoutOrigin()
                    .setEventContext(contextWithoutOrigin())
                    .build();
            var event = event(context);
            assertThrowsFor(event);
        }

        @SuppressWarnings({"CheckReturnValue", "ResultOfMethodCallIgnored"})
        /* Method called to throw the exception. */
        private void assertThrowsFor(Event event) {
            assertThrows(IllegalStateException.class, event::tenant);
        }

        private EventContext.Builder contextWithoutOrigin() {
            return context.toBuilder()
                          .clearOrigin();
        }
    }

    @Nested
    @DisplayName("obtain")
    class ContextProperties {

        @Test
        @DisplayName("actor")
        void actor() {
            assertThat(context.actor())
                    .isEqualTo(context.getPastMessage()
                                      .getActorContext()
                                      .getActor());
        }

        @Test
        @DisplayName("producer")
        void producer() {
            var msg = unpack(context.getProducerId(), StringValue.class);
            var id = (String) context.producer();
            assertThat(id)
                 .isEqualTo(msg.getValue());
        }

        @Test
        @DisplayName("timestamp")
        void timestamp() {
            assertThat(context.timestamp())
                .isEqualTo(context.getTimestamp());
        }

        @Test
        @DisplayName("instant")
        void instant() {
            assertThat(context.instant())
                .isEqualTo(InstantConverter.reversed()
                                           .convert(context.timestamp()));
        }
    }
}
