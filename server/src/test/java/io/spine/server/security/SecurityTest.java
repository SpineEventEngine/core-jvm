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

package io.spine.server.security;

import com.example.ForeignClass;
import io.spine.given.NonServerClass;
import io.spine.system.server.given.SystemConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import static io.spine.testing.Assertions.assertHasPrivateParameterlessCtor;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.fail;

@DisplayName("`Security` should")
class SecurityTest {

    @Test
    @DisplayName("have private constructor")
    void hasPrivateConstructor() {
        assertHasPrivateParameterlessCtor(Security.class);
    }

    @Nested
    @DisplayName("restrict callers to `io.spine.server` packages")
    class ServerFramework {

        @Test
        @DisplayName("allowing calls from `io.spine.server` packages")
        void allowFormServerPackages() {
            try {
                guardedCall();
            } catch (Exception e) {
                fail(e);
            }
        }

        @Test
        @DisplayName("allowing calls form the `io.spine.system.server` packages")
        void allowFromSystemServerPackages() {
            try {
                SystemConfig.guardedCall();
            } catch (Exception e) {
                fail(e);
            }
        }

        @Test
        @DisplayName("prohibiting calls from outside of framework")
        void prohibitingFromOutside() {
            assertThrowsOn(ForeignClass::attemptToCallRestrictedApi);
        }

        @Test
        @DisplayName("prohibiting calls from non-server framework packages")
        void prohibitFrameworkButNonServer() {
            assertThrowsOn(NonServerClass::attemptToCallRestrictedApi);
        }
    }

    private static void assertThrowsOn(Executable executable) {
        assertThrows(SecurityException.class, executable);
    }

    /**
     * This is a guarded method, which is invoked from
     * the {@linkplain ServerFramework#allowFormServerPackages() test}, which should pass as the
     * test belongs to the {@code io.spine.server} package.
     */
    private static void guardedCall() {
        Security.allowOnlyFrameworkServer();
    }
}
