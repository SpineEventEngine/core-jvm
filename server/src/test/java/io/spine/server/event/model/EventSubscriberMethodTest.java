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

import com.google.common.testing.NullPointerTester;
import com.google.protobuf.Any;
import io.spine.base.Identifier;
import io.spine.core.Event;
import io.spine.core.EventContext;
import io.spine.server.event.model.given.subscriber.ExternalSubscriber;
import io.spine.server.event.model.given.subscriber.InvalidNoAnnotation;
import io.spine.server.event.model.given.subscriber.TestEventSubscriber;
import io.spine.server.event.model.given.subscriber.ValidOneParam;
import io.spine.server.model.given.Given;
import io.spine.server.type.EventEnvelope;
import io.spine.server.type.given.GivenEvent;
import io.spine.test.reflect.ProjectId;
import io.spine.test.reflect.event.RefProjectCreated;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.protobuf.AnyPacker.pack;
import static io.spine.testing.DisplayNames.NOT_ACCEPT_NULLS;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("`EventSubscriberMethod` should")
@SuppressWarnings({"DuplicateStringLiteralInspection", /* Common test display names. */
        "InnerClassMayBeStatic", "ClassCanBeStatic" /* JUnit nested classes cannot be static. */})
class EventSubscriberMethodTest {

    private static final SubscriberSignature signature = new SubscriberSignature();

    @Test
    @DisplayName(NOT_ACCEPT_NULLS)
    void passNullToleranceCheck() throws NoSuchMethodException {
        var defaultMethod =
                ValidOneParam.class.getDeclaredMethod("handle", RefProjectCreated.class);
        new NullPointerTester()
                .setDefault(Any.class, Any.getDefaultInstance())
                .setDefault(EventContext.class, EventContext.getDefaultInstance())
                .setDefault(Method.class, defaultMethod)
                .testAllPublicStaticMethods(EventSubscriberMethod.class);
    }

    @Test
    @DisplayName("invoke subscriber method")
    void invokeSubscriberMethod() {
        var subscriberObject = new ValidTwoParams();
        var createdMethod = signature.classify(subscriberObject.getMethod());
        assertTrue(createdMethod.isPresent());
        var subscriber = createdMethod.get();
        var msg = Given.EventMessage.projectCreated();

        var event = Event.newBuilder()
                .setId(GivenEvent.someId())
                .setContext(GivenEvent.context())
                .setMessage(pack(msg))
                .build();

        var envelope = EventEnvelope.of(event);
        subscriber.invoke(subscriberObject, envelope);

        assertThat(subscriberObject.handledMessages())
                .containsExactly(msg);
    }

    @Nested
    @DisplayName("consider subscriber invalid with")
    class ConsiderSubscriberInvalidWith {

        @Test
        @DisplayName("no annotation")
        void noAnnotation() {
            var method = new InvalidNoAnnotation().getMethod();
            assertFalse(signature.matches(method));
        }
    }

    @Nested
    @DisplayName("accept an event posted")
    class AcceptEvent {

        @Test
        @DisplayName("in its own Bounded Context")
        void domestic() {
            var subscriber = new ValidTwoParams();
            invoke(subscriber, /* external = */ false);
            assertThat(subscriber.handledMessages())
                    .hasSize(1);
        }

        @Test
        @DisplayName("in another Bounded Context")
        void external() {
            var subscriber = new ValidTwoParams();
            invoke(subscriber, /* external = */ true);
            assertThat(subscriber.handledMessages())
                    .hasSize(1);
        }

        @Test
        @DisplayName("in its own Bounded Context, to a parameter marked with deprecated `@External`")
        void domesticToDeprecatedExternal() {
            var subscriber = new ExternalSubscriber();
            invoke(subscriber, /* external = */ false);
            assertThat(subscriber.handledMessages())
                    .hasSize(1);
        }

        private void invoke(TestEventSubscriber subscriber, boolean external) {
            var method = subscriber.getMethod();
            var created = signature.classify(method);
            assertTrue(created.isPresent());
            var modelMethod = created.get();
            var context = GivenEvent.context()
                    .toBuilder()
                    .setExternal(external)
                    .build();
            var eventMessage = RefProjectCreated.newBuilder()
                    .setProjectId(ProjectId.newBuilder().setId(Identifier.newUuid()))
                    .build();
            var event = Event.newBuilder()
                    .setId(GivenEvent.someId())
                    .setMessage(pack(eventMessage))
                    .setContext(context)
                    .build();
            var envelope = EventEnvelope.of(event);
            modelMethod.invoke(subscriber, envelope);
        }
    }
}
