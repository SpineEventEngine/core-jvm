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

/**
 * Provides a nested {@code private} Java class that has a {@code public} method.
 *
 * <p>The class is written in Java because Kotlin visibility does not apply to Java methods.
 */
public final class PrivateJavaClass {

    /**
     * Prevents instantiation of this utility class.
     */
    private PrivateJavaClass() {
    }

    /**
     * Obtains the {@code private} class.
     */
    public static Class<?> get() {
        return Nested.class;
    }

    /**
     * The class provided by {@link #get()}.
     */
    private static final class Nested {

        @SuppressWarnings({
                "unused" /* Accessed via reflection. */,
                "EffectivelyPrivate" /* Tests need a `public` method of a `private` class. */
        })
        public void plain(String value) {
            // Do nothing.
        }
    }
}
