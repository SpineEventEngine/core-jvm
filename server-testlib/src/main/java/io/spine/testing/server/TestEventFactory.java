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

package io.spine.testing.server;

import com.google.errorprone.annotations.CheckReturnValue;
import com.google.protobuf.Any;
import com.google.protobuf.Message;
import com.google.protobuf.Timestamp;
import io.spine.base.EventMessage;
import io.spine.base.Identifier;
import io.spine.core.Event;
import io.spine.core.Version;
import io.spine.server.event.EventFactory;
import io.spine.server.event.EventOrigin;
import io.spine.server.type.CommandEnvelope;
import io.spine.server.type.MessageEnvelope;
import io.spine.testing.client.TestActorRequestFactory;
import org.jspecify.annotations.Nullable;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.protobuf.AnyPacker.pack;

/**
 * The factory for producing events for tests.
 */
@CheckReturnValue
public class TestEventFactory extends EventFactory {

    private TestEventFactory(MessageEnvelope<?, ?, ?> origin, Any producerId) {
        super(EventOrigin.fromAnotherMessage(origin), producerId);
    }

    private static Any toAny(Message producerId) {
        return producerId instanceof Any any
               ? any
               : Identifier.pack(producerId);
    }

    public static TestEventFactory newInstance(Message producerId, Class<?> testSuiteClass) {
        var id = toAny(producerId);
        return newInstance(id, new TestActorRequestFactory(testSuiteClass));
    }

    public static TestEventFactory newInstance(Message producerId,
                                               TestActorRequestFactory requestFactory) {
        checkNotNull(requestFactory);
        var id = toAny(producerId);
        var cmd = CommandEnvelope.of(requestFactory.generateCommand());
        return new TestEventFactory(cmd, id);
    }

    public static TestEventFactory newInstance(TestActorRequestFactory requestFactory) {
        checkNotNull(requestFactory);
        Message producerId = requestFactory.actor();
        return newInstance(pack(producerId), requestFactory);
    }

    public static TestEventFactory newInstance(Class<?> testSuiteClass) {
        checkNotNull(testSuiteClass);
        return newInstance(new TestActorRequestFactory(testSuiteClass));
    }

    /**
     * Creates an event produced at the passed time.
     */
    public Event createEvent(EventMessage message, @Nullable Version version, Timestamp atTime) {
        checkNotNull(message);
        checkNotNull(atTime);
        var event = version != null
                    ? createEvent(message, version)
                    : createEvent(message);
        var context = event.context()
                .toBuilder()
                .setTimestamp(atTime)
                .build();
        var result = event.toBuilder()
                .setContext(context)
                .build();
        return result;
    }
}
