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

package io.spine.given;

import io.spine.server.security.GivenRestrictedApi;

/**
 * A test environment class for {@link io.spine.server.security.InvocationGuardTest},
 * which belongs to the framework namespace but is outside of the {@code io.spine.server} package.
 *
 * @see io.spine.server.security.InvocationGuardTest.ServerFramework#prohibitFrameworkButNonServer
 */
public final class NonServerClass {

    private NonServerClass() {}

    public static void attemptToCallRestrictedApi() {
        GivenRestrictedApi.guardedMethod();
    }
}
