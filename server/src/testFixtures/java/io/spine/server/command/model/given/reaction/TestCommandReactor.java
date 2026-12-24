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

package io.spine.server.command.model.given.reaction;

import io.spine.server.command.model.CommandingReaction;
import io.spine.server.event.EventReceiver;
import io.spine.testing.server.model.ModelTests;

import java.lang.reflect.Method;

/**
 * Abstract base for test environment classes for testing
 * {@link CommandingReaction} receptors.
 *
 * <p>Derived classes must declare a method called {@linkplain #METHOD_NAME commandOn} so that
 * the method can be {@linkplain #getMethod() obtained} from the code of tests.
 */
public abstract class TestCommandReactor implements EventReceiver {

    @SuppressWarnings("WeakerAccess") // it's part of the API.
    public static final String METHOD_NAME = "commandOn";

    public Method getMethod() {
        return ModelTests.getMethod(getClass(), METHOD_NAME);
    }
}
