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

package io.spine.server.event;

import com.google.protobuf.Any;
import io.spine.server.type.CommandEnvelope;
import io.spine.test.command.event.MandatoryFieldEvent;
import io.spine.testing.TestValues;
import io.spine.testing.client.TestActorRequestFactory;
import io.spine.validation.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.spine.base.Identifier.pack;
import static io.spine.testing.TestValues.newUuidValue;
import static io.spine.testing.TestValues.nullRef;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("`EventFactory` should")
class EventFactoryTest {

    private final TestActorRequestFactory requestFactory = new TestActorRequestFactory(getClass());

    private Any producerId;
    private CommandEnvelope origin;

    @BeforeEach
    void setUp() {
        producerId = pack(newUuidValue());
        origin = CommandEnvelope.of(requestFactory.generateCommand());
    }

    @Test
    @DisplayName("require producer ID")
    void requireProducerId() {
        assertThrows(NullPointerException.class, () -> EventFactory.on(origin, nullRef()));
    }

    @Test
    @DisplayName("require origin")
    void requireOrigin() {
        assertThrows(NullPointerException.class,
                     () -> EventFactory.on(TestValues.<CommandEnvelope>nullRef(), producerId));
    }

    @Test
    @DisplayName("validate event messages before creation")
    void validateCreatedMessages() {
        var factory = EventFactory.on(origin, producerId);
        assertThrows(ValidationException.class,
                     () -> factory.createEvent(MandatoryFieldEvent.getDefaultInstance(), null));
    }
}
