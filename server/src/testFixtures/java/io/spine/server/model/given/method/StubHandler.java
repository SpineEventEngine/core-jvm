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

package io.spine.server.model.given.method;

import com.google.protobuf.BoolValue;
import io.spine.core.EventContext;
import io.spine.test.model.ModProjectCreated;
import io.spine.test.model.ModProjectStarted;

import java.io.IOException;
import java.lang.reflect.Method;

public class StubHandler {

    private boolean onInvoked;
    private boolean handleInvoked;

    private static void throwCheckedException(
            @SuppressWarnings("unused") BoolValue message) throws Exception {
        throw new IOException("Throw new checked exception");
    }

    private static void throwRuntimeException(
            @SuppressWarnings("unused") BoolValue message) throws RuntimeException {
        throw new RuntimeException("Throw new runtime exception");
    }

    public static Method getTwoParameterMethod() {
        Method method;
        Class<?> clazz = StubHandler.class;
        try {
            method = clazz.getMethod("on", ModProjectCreated.class, EventContext.class);
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
        return method;
    }

    public static Method getOneParameterMethod() {
        Method method;
        Class<?> clazz = StubHandler.class;
        try {
            method = clazz.getDeclaredMethod("handle", ModProjectStarted.class);
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
        return method;
    }

    public static Method getMethodWithCheckedException() {
        Method method;
        Class<?> clazz = StubHandler.class;
        try {
            method = clazz.getDeclaredMethod("throwCheckedException", BoolValue.class);
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
        return method;
    }

    public static Method getMethodWithRuntimeException() {
        Method method;
        Class<?> clazz = StubHandler.class;
        try {
            method = clazz.getDeclaredMethod("throwRuntimeException", BoolValue.class);
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
        return method;
    }

    @SuppressWarnings("unused" /* to declare a method with two params. */)
    public void on(ModProjectCreated message, EventContext context) {
        onInvoked = true;
    }

    @SuppressWarnings("unused") // The method is used via reflection.
    private void handle(ModProjectStarted message) {
        handleInvoked = true;
    }

    public boolean wasOnInvoked() {
        return onInvoked;
    }

    public boolean wasHandleInvoked() {
        return handleInvoked;
    }
}
