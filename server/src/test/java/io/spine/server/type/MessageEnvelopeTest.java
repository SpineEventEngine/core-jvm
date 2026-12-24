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

package io.spine.server.type;

import com.google.common.testing.EqualsTester;
import com.google.common.testing.NullPointerTester;
import com.google.protobuf.Message;
import io.spine.type.MessageClass;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.spine.protobuf.Messages.isDefault;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * An abstract test suite for all the tests of {@link MessageEnvelope} implementations.
 */
public abstract class MessageEnvelopeTest<O extends Message,
                                          E extends MessageEnvelope<?, O, ?>,
                                          C extends MessageClass<?>> {

    protected abstract O outerObject();

    protected abstract E toEnvelope(O obj);

    protected abstract C getMessageClass(O obj);

    @Test
    @DisplayName("not accept `null`s on construction")
    void notAcceptNullsOnConstruction() {
        var obj = outerObject();
        @SuppressWarnings("unchecked") // Due to generics.
        var objectClass = (Class<O>) obj.getClass();
        @SuppressWarnings("unchecked") // Due to generics.
        var envelopeClass = (Class<E>) toEnvelope(obj).getClass();
        new NullPointerTester()
                .setDefault(objectClass, obj)
                .testAllPublicStaticMethods(envelopeClass);
    }

    @Test
    @DisplayName("obtain outer object")
    void getOuterObject() {
        var obj = outerObject();
        var envelope = toEnvelope(obj);
        assertEquals(obj, envelope.outerObject());
    }

    @Test
    @DisplayName("extract message")
    void extractMessage() {
        var envelope = toEnvelope(outerObject());
        var commandMessage = envelope.message();
        assertNotNull(commandMessage);
        assertFalse(isDefault(commandMessage));
    }

    @Test
    @DisplayName("obtain message class")
    void getMessageClass() {
        var obj = outerObject();
        var envelope = toEnvelope(obj);
        assertEquals(getMessageClass(obj), envelope.messageClass());
    }

    @Test
    @DisplayName("support equality")
    void supportEquality() {
        var oneMessage = outerObject();
        var anotherMessage = outerObject();

        var oneEnvelope = toEnvelope(oneMessage);
        var anotherEnvelope = toEnvelope(anotherMessage);

        new EqualsTester().addEqualityGroup(oneEnvelope)
                          .addEqualityGroup(anotherEnvelope)
                          .testEquals();
    }
}
