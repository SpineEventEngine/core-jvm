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

package io.spine.server.model;

import com.google.errorprone.annotations.Immutable;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Handler method arguments extracted from a signal.
 */
@Immutable
public final class ExtractedArguments {

    @SuppressWarnings("Immutable") // This array is never changed or exposed.
    private final Object[] args;

    private ExtractedArguments(Object[] args) {
        this.args = args;
    }

    /**
     * Creates {@code ExtractedArguments} with one argument.
     */
    public static ExtractedArguments ofOne(Object arg) {
        checkNotNull(arg);
        return new ExtractedArguments(new Object[]{arg});
    }

    /**
     * Creates {@code ExtractedArguments} with two arguments.
     */
    public static ExtractedArguments ofTwo(Object first, Object second) {
        checkNotNull(first);
        checkNotNull(second);
        return new ExtractedArguments(new Object[]{first, second});
    }

    /**
     * Creates {@code ExtractedArguments} with three arguments.
     */
    public static ExtractedArguments ofTree(Object first, Object second, Object third) {
        checkNotNull(first);
        checkNotNull(second);
        checkNotNull(third);
        return new ExtractedArguments(new Object[]{first, second, third});
    }

    /**
     * Invokes the given method of the given receiver with these arguments.
     */
    Object invokeMethod(Method method, Object receiver)
            throws InvocationTargetException, IllegalAccessException {
        return method.invoke(receiver, args);
    }
}
