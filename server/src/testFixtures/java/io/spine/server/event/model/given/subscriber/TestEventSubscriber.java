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

package io.spine.server.event.model.given.subscriber;

import io.spine.server.event.EventReceiver;
import io.spine.testing.server.model.ModelTests;

import java.lang.reflect.Method;

/**
 * The abstract base for test subscriber classes.
 *
 * <p>The purpose of this class is to obtain a reference to a
 * {@linkplain #HANDLER_METHOD_NAME single subscriber method}.
 * This reference will be later used for assertions.
 */
public abstract class TestEventSubscriber implements EventReceiver {

    private static final String HANDLER_METHOD_NAME = "handle";

    public Method getMethod() {
        return ModelTests.getMethod(getClass(), HANDLER_METHOD_NAME);
    }
}
