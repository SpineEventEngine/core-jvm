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

package com.example;

import io.spine.server.BoundedContext;
import io.spine.server.security.GivenRestrictedApi;
import io.spine.server.security.Security;

/**
 * A test environment class from outside the framework package structure for testing
 * {@link Security#allowOnlyFrameworkServer()}.
 *
 * @see io.spine.server.security.InvocationGuardTest.ServerFramework#prohibitingFromOutside()
 */
public final class ForeignClass {

    private ForeignClass() {}

    public static void attemptToCallRestrictedApi() {
        GivenRestrictedApi.guardedMethod();
    }

    public static void callInternalOf(BoundedContext context) {
        context.internalAccess();
    }

    /**
     * Creates the internal access to the given context, bypassing
     * {@link BoundedContext#internalAccess()}.
     *
     * <p>Java code can call the constructor because Kotlin compiles
     * an {@code internal} constructor as {@code public}.
     */
    public static void createInternalAccessOf(BoundedContext context) {
        context.new InternalAccess();
    }
}
