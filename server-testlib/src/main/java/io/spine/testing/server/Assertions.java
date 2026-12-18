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

import com.google.protobuf.Message;
import io.spine.base.CommandMessage;
import io.spine.base.EventMessage;
import io.spine.server.type.CommandClass;
import io.spine.server.type.EventClass;
import io.spine.type.MessageClass;

import java.util.Collection;
import java.util.function.Function;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.truth.Truth.assertThat;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Common assertions for server-side testing.
 */
public final class Assertions {

    /** Prevents instantiation of this utility class. */
    private Assertions() {
    }

    /**
     * Asserts that each of the expected command classes is available in the given collection.
     */
    @SafeVarargs
    public static void assertCommandClasses(Collection<CommandClass> commandClasses,
                                            Class<? extends CommandMessage>... expected) {
        assertContains(commandClasses, CommandClass::from, expected);
    }

    /**
     * Asserts that each of the expected event classes is available in the given collection.
     */
    @SafeVarargs
    public static void assertEventClasses(Collection<EventClass> eventClasses,
                                          Class<? extends EventMessage>... expected) {
        assertContains(eventClasses, EventClass::from, expected);
    }

    @SafeVarargs
    private static <C extends MessageClass<?>, M extends Message>
    void assertContains(Collection<C> collection,
                        Function<Class<M>, C> func,
                        Class<? extends M>...classes) {
        checkNotNull(collection);
        checkNotNull(classes);
        for (var cls : classes) {
            assertNotNull(cls);
            @SuppressWarnings("unchecked") // OK for tests.
            var messageType = (Class<M>) cls;
            var messageClass = func.apply(messageType);
            assertTrue(collection.contains(messageClass));
        }
    }

    /**
     * Asserts that passed event classes are exactly as expected.
     *
     * <p>The order is not taken into account.
     */
    @SafeVarargs
    public static void assertEventClassesExactly(Iterable<EventClass> eventClasses,
                                                 Class<? extends EventMessage>... expected) {
        assertThat(eventClasses).containsExactlyElementsIn(EventClass.setOf(expected));
    }

    /**
     * Asserts that passed command classes are exactly as expected.
     *
     * <p>The order is not taken into account.
     */
    @SafeVarargs
    public static void assertCommandClassesExactly(Iterable<CommandClass> commandClasses,
                                                   Class<? extends CommandMessage>... expected) {
        assertThat(commandClasses).containsExactlyElementsIn(CommandClass.setOf(expected));
    }
}
