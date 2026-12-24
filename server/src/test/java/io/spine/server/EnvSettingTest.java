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

package io.spine.server;

import io.spine.environment.DefaultMode;
import io.spine.environment.Environment;
import io.spine.environment.EnvironmentType;
import io.spine.environment.Tests;
import io.spine.server.given.environment.Local;
import io.spine.server.storage.StorageFactory;
import io.spine.server.storage.memory.InMemoryStorageFactory;
import io.spine.server.storage.system.given.MemoizingStorageFactory;
import io.spine.testing.TestValues;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Stream;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.testing.Assertions.assertNpe;
import static io.spine.testing.TestValues.nullRef;

@DisplayName("`EnvSetting` should")
@SuppressWarnings("DuplicateStringLiteralInspection")
class EnvSettingTest {

    @Nested
    @DisplayName("not allow to configure a `null` value ")
    class NoNulls {

        @Test
        @DisplayName("when using a ctor to define the fallback value")
        void forCtor() {
            assertNpe(() -> new EnvSetting<StorageFactory>(nullRef(), TestValues::nullRef));
            assertNpe(() -> new EnvSetting<StorageFactory>(DefaultMode.class, nullRef()));
        }

        @Test
        @DisplayName("for the `DefaultMode` environment")
        void forProd() {
            testNoNullsForEnv(DefaultMode.class);
        }

        @Test
        @DisplayName("for the `Tests` environment")
        void forTests() {
            testNoNullsForEnv(Tests.class);
        }

        @Test
        @DisplayName("for a user-defined environment")
        void forUserDefined() {
            testNoNullsForEnv(Local.class);
        }

        @Test
        @DisplayName("using the `null` as the env value")
        @SuppressWarnings("ThrowableNotThrown")
        void forEnv() {
            var setting = new EnvSetting<StorageFactory>();
            assertNpe(() -> setting.use(InMemoryStorageFactory.newInstance(), null));
        }

        @SuppressWarnings({
                "ThrowableNotThrown",
                "DataFlowIssue"     /* Passing `null`s as parameters. */
        })
        private static void testNoNullsForEnv(Class<? extends EnvironmentType<?>> envType) {
            EnvSetting<?> setting = new EnvSetting<Void>();
            assertNpe(() -> setting.use(null, envType));
            assertNpe(() -> setting.lazyUse(null, envType));
        }
    }

    @Nested
    @DisplayName("return a value")
    @SuppressWarnings("OptionalGetWithoutIsPresent")
    class ReturnValue {

        @Test
        @DisplayName("for the `DefaultMode` environment")
        void forDefaultMode() {
            testReturnsForEnv(DefaultMode.class);
        }

        @Test
        @DisplayName("for the `Tests` environment")
        void forTests() {
            testReturnsForEnv(Tests.class);
        }

        @Test
        @DisplayName("for a user-defined environment type")
        void forUserDefinedType() {
            testReturnsForEnv(Local.class);
        }

        @Test
        @DisplayName("for the current environment type")
        void forCurrentEnv() {
            var environment = Environment.instance();
            var factory = InMemoryStorageFactory.newInstance();
            var storageFactory = new EnvSetting<StorageFactory>();
            storageFactory.use(factory, environment.type());
            assertThat(storageFactory.value()).isSameInstanceAs(factory);
        }

        private static void testReturnsForEnv(Class<? extends EnvironmentType<?>> type) {
            var factory = InMemoryStorageFactory.newInstance();
            var storageFactory = new EnvSetting<StorageFactory>();
            storageFactory.use(factory, type);
            assertThat(storageFactory.optionalValue(type))
                    .isPresent();
            assertThat(storageFactory.optionalValue(type)
                                     .get()).isSameInstanceAs(factory);
        }

        @Nested
        @DisplayName("when trying to assign a default value")
        class AssignDefault {

            @Test
            @DisplayName("assign for a missing `DefaultMode` environment")
            void assignDefaultForProd() {
                testAssignsDefaultForEnv(DefaultMode.class);
            }

            @Test
            @DisplayName("retain the original `DefaultMode` env value")
            void retainForProd() {
                testRetainsDefaultForEnv(DefaultMode.class);
            }

            @Test
            @DisplayName("assign for a missing custom environment")
            void assignDefaultForCustom() {
                testAssignsDefaultForEnv(Local.class);
            }

            @Test
            @DisplayName("retain the original value for a custom environment")
            void retainForCustom() {
                testRetainsDefaultForEnv(Local.class);
            }

            @Test
            @DisplayName("assign for a missing `Tests` env value")
            void assignDefaultForTests() {
                testRetainsDefaultForEnv(Tests.class);
            }

            @Test
            @DisplayName("retain the original `Tests` env value")
            void retainForTests() {
                testRetainsDefaultForEnv(Tests.class);
            }

            void testAssignsDefaultForEnv(Class<? extends EnvironmentType<?>> type) {
                var memoizingFactory = new MemoizingStorageFactory();
                var storageFactory =
                        new EnvSetting<StorageFactory>(type, () -> memoizingFactory);
                assertThat(storageFactory.value(type))
                        .isSameInstanceAs(memoizingFactory);
            }

            void testRetainsDefaultForEnv(Class<? extends EnvironmentType<?>> type) {
                var defaultFactory = new MemoizingStorageFactory();
                var storageFactory =
                        new EnvSetting<StorageFactory>(type, () -> defaultFactory);

                var actualFactory = new MemoizingStorageFactory();
                storageFactory.use(actualFactory, type);

                assertThat(storageFactory.value(type)).isSameInstanceAs(actualFactory);
            }
        }
    }

    @Nested
    @DisplayName("allow to configure the values lazily")
    class Lazy {

        @Test
        @DisplayName("for the `DefaultMode` environment")
        void forDefaultMode() {
            testLazyForEnv(DefaultMode.class);
        }

        @Test
        @DisplayName("for the `Tests` environment")
        void forTests() {
            testLazyForEnv(Tests.class);
        }

        @Test
        @DisplayName("for a user-defined environment type")
        void forUserDefinedType() {
            testLazyForEnv(Local.class);
        }

        private static void testLazyForEnv(Class<? extends EnvironmentType<?>> type) {
            var factory = InMemoryStorageFactory.newInstance();
            var storageFactory = new EnvSetting<StorageFactory>();
            var resolved = new AtomicBoolean(false);
            storageFactory.lazyUse(() -> {
                resolved.set(true);
                return factory;
            }, type);
            assertThat(resolved.get()).isFalse();

            var actual = storageFactory.optionalValue(type);

            assertThat(actual).isPresent();
            assertThat(resolved.get()).isTrue();
            assertThat(actual.get()).isSameInstanceAs(factory);
        }
    }

    @Test
    @DisplayName("reset the value for all environments")
    void resetTheValues() {
        var prodStorageFactory = InMemoryStorageFactory.newInstance();
        var testingStorageFactory = new MemoizingStorageFactory();
        var localStorageFactory = InMemoryStorageFactory.newInstance();

        var storageFactory = new EnvSetting<StorageFactory>();
        storageFactory.use(prodStorageFactory, DefaultMode.class)
                      .use(testingStorageFactory, Tests.class)
                      .use(localStorageFactory, Local.class);

        storageFactory.reset();

        Stream.of(DefaultMode.class, Tests.class, Local.class)
              .map(storageFactory::optionalValue)
              .forEach(s -> assertThat(s).isEmpty());
    }

    @Test
    @DisplayName("run an operation against a value if it's present")
    void runThrowableConsumer() {
        var storageFactory = new MemoizingStorageFactory();

        var storageSetting = new EnvSetting<StorageFactory>();

        storageSetting.use(storageFactory, DefaultMode.class);
        storageSetting.ifPresentForEnvironment(DefaultMode.class, AutoCloseable::close);

        assertThat(storageFactory.isClosed()).isTrue();
    }

    @Test
    @DisplayName("run an operation for all present values")
    void runOperationForAll() {
        var prodStorageFactory = new MemoizingStorageFactory();
        var testingStorageFactory = new MemoizingStorageFactory();
        var localStorageFactory = new MemoizingStorageFactory();

        var storageSetting = new EnvSetting<StorageFactory>();

        storageSetting.use(prodStorageFactory, DefaultMode.class)
                      .use(testingStorageFactory, Tests.class)
                      .use(localStorageFactory, Local.class);

        storageSetting.apply(AutoCloseable::close);

        assertThat(prodStorageFactory.isClosed()).isTrue();
        assertThat(testingStorageFactory.isClosed()).isTrue();
        assertThat(localStorageFactory.isClosed()).isTrue();
    }
}
