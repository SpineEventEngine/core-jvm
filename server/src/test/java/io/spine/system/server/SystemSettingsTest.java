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

package io.spine.system.server;

import io.spine.environment.Environment;
import io.spine.environment.DefaultMode;
import io.spine.environment.Tests;
import io.spine.server.given.environment.Local;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.concurrent.Executor;
import java.util.concurrent.ForkJoinPool;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrowsExactly;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

@DisplayName("`SystemSettings` should")
class SystemSettingsTest {

    private final Environment env = Environment.instance();

    @AfterEach
    void resetEnv() {
        Environment.instance()
                   .reset();
    }

    @Nested
    @DisplayName("by default")
    class ByDefault {

        @Test
        @DisplayName("disable command log")
        void disableCommandLog() {
            var settings = SystemSettings.defaults();
            assertFalse(settings.includeCommandLog());
        }

        @Test
        @DisplayName("disable event store")
        void disableEventStore() {
            var settings = SystemSettings.defaults();
            assertFalse(settings.includePersistentEvents());
        }

        @Test
        @DisplayName("disallow parallel posting of system events in the `Test` environment")
        void disallowParallelPostingInTestEnv() {
            assumeTrue(env.is(Tests.class));
            var settings = SystemSettings.defaults();
            assertFalse(settings.postEventsInParallel());
        }

        @Nested
        @DisplayName("allow parallel posting of system events")
        class AllowParallelPosting {

            @Test
            @DisplayName("in the `Production` environment")
            void inProductionEnv() {
                env.setTo(DefaultMode.class);
                var settings = SystemSettings.defaults();
                assertTrue(settings.postEventsInParallel());
            }

            @Test
            @DisplayName("in a custom environment")
            void inCustomEnv() {
                env.setTo(Local.class);
                var settings = SystemSettings.defaults();
                assertTrue(settings.postEventsInParallel());
            }
        }
    }

    @Nested
    @DisplayName("configure")
    class Configure {

        @Test
        @DisplayName("command log")
        void commandLog() {
            var settings = SystemSettings.defaults();
            settings.enableCommandLog();
            assertTrue(settings.includeCommandLog());
        }

        @Test
        @DisplayName("event store")
        void eventStore() {
            var settings = SystemSettings.defaults();
            settings.persistEvents();
            assertTrue(settings.includePersistentEvents());
        }

        @Nested
        @DisplayName("system events to be posted")
        class SystemEventsPosted {

            @Test
            @DisplayName("directly in the current thread")
            void usingCurrentThread() {
                env.setTo(DefaultMode.class);
                var settings = SystemSettings.defaults();
                assumeTrue(settings.postEventsInParallel());

                settings.disableParallelPosting();
                assertFalse(settings.postEventsInParallel());
            }

            @Test
            @DisplayName("using the passed `Executor`")
            void usingPassedExecutor() {
                env.setTo(DefaultMode.class);
                var settings = SystemSettings.defaults();
                assumeTrue(settings.postEventsInParallel());
                assertDefaultExecutor(settings);

                var executor = (Executor) command -> { };
                settings.useCustomPostingExecutor(executor);
                var newExecutor = settings.freeze().postingExecutor();
                assertSame(newExecutor, executor);
            }

            @Test
            @DisplayName("using the default `Executor`")
            void usingDefaultExecutor() {
                env.setTo(DefaultMode.class);
                var executor = (Executor) command -> { };
                var settings = SystemSettings.defaults();
                assumeTrue(settings.postEventsInParallel());
                settings.useCustomPostingExecutor(executor);
                var currentExecutor = settings.freeze().postingExecutor();
                assertSame(currentExecutor, executor);

                settings.useDefaultPostingExecutor();
                assertDefaultExecutor(settings);
            }
        }
    }

    @Nested
    @DisplayName("not configure posting executor")
    class NotConfigurePostingExecutor {

        @Test
        @DisplayName("when parallel posting is disabled")
        void whenParallelPostingDisabled() {
            env.setTo(Tests.class);
            var executor = (Executor) command -> { };
            var settings = SystemSettings.defaults();
            assertFalse(settings.postEventsInParallel());
            assertThrowsExactly(
                    IllegalStateException.class,
                    () -> settings.useCustomPostingExecutor(executor)
            );
        }
    }

    private static void assertDefaultExecutor(SystemSettings settings) {
        var postingExecutor = settings.freeze().postingExecutor();
        assertEquals(postingExecutor.getClass(), ForkJoinPool.class);
    }
}
