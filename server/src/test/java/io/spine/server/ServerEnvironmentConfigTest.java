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

import com.google.common.testing.NullPointerTester;
import io.spine.base.Identifier;
import io.spine.environment.DefaultMode;
import io.spine.environment.Environment;
import io.spine.environment.EnvironmentType;
import io.spine.environment.Tests;
import io.spine.server.delivery.Delivery;
import io.spine.server.delivery.UniformAcrossAllShards;
import io.spine.server.delivery.memory.InMemoryShardedWorkRegistry;
import io.spine.server.given.environment.Local;
import io.spine.server.storage.StorageFactory;
import io.spine.server.storage.memory.InMemoryStorageFactory;
import io.spine.server.storage.system.SystemAwareStorageFactory;
import io.spine.server.storage.system.given.MemoizingStorageFactory;
import io.spine.server.trace.TracerFactory;
import io.spine.server.trace.given.MemoizingTracerFactory;
import io.spine.server.transport.ChannelId;
import io.spine.server.transport.Publisher;
import io.spine.server.transport.Subscriber;
import io.spine.server.transport.TransportFactory;
import io.spine.server.transport.memory.InMemoryTransportFactory;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static com.google.common.truth.Truth.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests configuration of “features” of {@link ServerEnvironment}.
 *
 * @see ServerEnvironmentTest
 */
@DisplayName("`ServerEnvironment` should allow configuration of")
class ServerEnvironmentConfigTest {

    private static final Environment environment = Environment.instance();

    /**
     * The builder of the environment under the test, created for each test.
     */
    private final ServerEnvironment.Builder builder = ServerEnvironment.newBuilder();

    /**
     * The environment under the test, built on the first call to {@link #serverEnvironment()}.
     */
    private @Nullable ServerEnvironment built;

    @AfterEach
    void resetAndBackToTests() {
        environment.reset();
        environment.setTo(Tests.class);
        Local.disable();
    }

    /**
     * Starts configuring the environment under the test for the given type.
     */
    private ServerEnvironment.TypeConfigurator under(Class<? extends EnvironmentType<?>> type) {
        var configurator = new AtomicReference<ServerEnvironment.TypeConfigurator>();
        builder.under(type, configurator::set);
        return configurator.get();
    }

    /**
     * Obtains the environment under the test, building it on the first call.
     */
    private ServerEnvironment serverEnvironment() {
        if (built == null) {
            built = builder.build();
        }
        return built;
    }

    @Test
    @DisplayName("its parts rejecting `null` arguments")
    void nullCheck() {
        var configurator = under(Tests.class);
        new NullPointerTester().testAllPublicInstanceMethods(configurator);
    }

    @Nested
    @DisplayName("`TransportFactory` for")
    class OfTransportFactory {

        private void assertValue(TransportFactory factory) {
            assertThat(serverEnvironment().transportFactory())
                    .isSameInstanceAs(factory);
        }

        @Nested
        @DisplayName("`Production`")
        class ForProd {

            @BeforeEach
            void turnToProduction() {
                environment.setTo(DefaultMode.class);
            }

            @Test
            @DisplayName("throw an `IllegalStateException` if not configured")
            void throwsIfNotConfigured() {
                assertThrows(IllegalStateException.class,
                             () -> serverEnvironment().transportFactory());
            }
            @Test
            @DisplayName("return configured instance in Production")
            void productionValue() {
                TransportFactory factory = new StubTransportFactory();
                under(DefaultMode.class).use(factory);
                assertValue(factory);
            }
        }

        @Nested
        @DisplayName("`Tests`")
        class ForTests {

            @Test
            @DisplayName("returning explicitly set value")
            void setExplicitly() {
                TransportFactory factory = new StubTransportFactory();
                under(Tests.class).use(factory);
                assertValue(factory);
            }
            @Test
            @DisplayName("returning an `InMemoryTransportFactory` when not set")
            void notSet() {
                environment.setTo(Tests.class);
                assertThat(serverEnvironment().transportFactory())
                        .isInstanceOf(InMemoryTransportFactory.class);
            }
        }

        @Nested
        @DisplayName("custom environment")
        class ForCustom {

            @BeforeEach
            void setCustom() {
                environment.setTo(Local.class);
                Local.enable();
            }

            @Test
            @DisplayName("throwing an `IllegalStateException` if not set")
            void illegalState() {
                assertThrows(IllegalStateException.class,
                             () -> serverEnvironment().transportFactory());
            }

            @Test
            @DisplayName("returning a configured instance")
            void ok() {
                var factory = InMemoryTransportFactory.newInstance();
                under(Local.class).use(factory);
                assertValue(factory);
            }
        }

        @Test
        @DisplayName("via function")
        void viaFn() {
            TransportFactory factory = new StubTransportFactory();
            var fn = new ReturnValue<>(factory);

            under(Tests.class).useTransportFactory(fn);

            assertValue(factory);
            assertThat(fn.typePassed())
                    .isEqualTo(Tests.class);
        }
    }

    @Nested
    @DisplayName("`Delivery`")
    class OfDelivery {

        private Class<? extends EnvironmentType<?>> currentType;

        private void assertValue(Delivery delivery) {
            assertThat(serverEnvironment().delivery())
                    .isSameInstanceAs(delivery);
        }

        @BeforeEach
        void rememberCurrentType() {
            currentType = environment.type();
        }

        @Test
        @DisplayName("to default back to `Local` if no delivery is set")
        void defaultsToLocal() {
            var delivery = serverEnvironment().delivery();
            assertThat(delivery).isNotNull();
        }

        @Test
        @DisplayName("to a custom mechanism")
        void customValue() {
            var customDelivery = customDelivery();
            under(currentType).use(customDelivery);

            assertValue(customDelivery);
        }

        @Test
        @DisplayName("via a function")
        void viaFn() {
            var valueFromFunction = customDelivery();
            var fn = new ReturnValue<>(valueFromFunction);
            under(currentType).useDelivery(fn);

            assertValue(valueFromFunction);
            assertThat(fn.typePassed())
                    .isEqualTo(currentType);
        }

        private Delivery customDelivery() {
            var nodeId = NodeId.newBuilder()
                    .setValue(Identifier.newUuid())
                    .build();
            return Delivery.newBuilder(nodeId)
                    .setStorageFactory(InMemoryStorageFactory.newInstance())
                    .setWorkRegistry(new InMemoryShardedWorkRegistry())
                    .setStrategy(UniformAcrossAllShards.forNumber(42))
                    .build();
        }
    }

    /**
     * Test fixture implementing {@link ServerEnvironment.Fn} that remembers a type
     * passed to {@link #apply(Class)} and returns the configured value.
     *
     * @param <R>
     *         the type of the configuration parameter
     */
    static final class ReturnValue<R> implements ServerEnvironment.Fn<R> {

        private @Nullable Class<? extends EnvironmentType<?>> typePassed;

        private final R value;

        ReturnValue(R value) {
            this.value = value;
        }

        @Override
        public R apply(Class<? extends EnvironmentType<?>> type) {
            typePassed = type;
            return value;
        }

        @Nullable Class<? extends EnvironmentType<?>> typePassed() {
            return typePassed;
        }
    }

    @Nested
    @DisplayName("`TracerFactory`")
    class OfTracerFactory {

        @Test
        @DisplayName("returning an instance for the production environment")
        void forProduction() {
            environment.setTo(DefaultMode.class);

            TracerFactory factory = new MemoizingTracerFactory();
            under(DefaultMode.class).use(factory);

            assertTracer(factory);
        }

        @Test
        @DisplayName("for the testing environment")
        void forTesting() {
            TracerFactory factory = new MemoizingTracerFactory();
            under(Tests.class).use(factory);

            assertTracer(factory);
        }

        @Test
        @DisplayName("for a custom environment")
        void forCustom() {
            environment.setTo(Local.class);

            TracerFactory factory = new MemoizingTracerFactory();
            under(Local.class).use(factory);

            assertTracer(factory);
        }

        private void assertTracer(TracerFactory expected) {
            assertThat(serverEnvironment().tracing())
                  .hasValue(expected);
        }

        @Test
        @DisplayName("for a custom environment, returning empty if it's disabled")
        void forCustomEmpty() {
            Local.disable();

            TracerFactory factory = new MemoizingTracerFactory();
            under(Local.class).use(factory);

            assertThat(serverEnvironment().tracing())
                  .isEmpty();
        }

        @Test
        @DisplayName("via a function")
        void viaFn() {
            TracerFactory factory = new MemoizingTracerFactory();
            var fn = new ReturnValue<>(factory);

            under(Tests.class).useTracerFactory(fn);
            assertTracer(factory);
            assertThat(fn.typePassed())
                    .isEqualTo(Tests.class);
        }
    }

    @Nested
    @DisplayName("`StorageFactory` for")
    class OfStorageFactory {

        private SystemAwareStorageFactory systemAwareFactory() {
            return (SystemAwareStorageFactory) serverEnvironment().storageFactory();
        }

        private void assertDelegateIs(StorageFactory factory) {
            var delegate = systemAwareFactory().delegate();
            assertThat(delegate)
                    .isEqualTo(factory);
        }

        @Nested
        @DisplayName("`Production`")
        class ForProduction {

            @BeforeEach
            void turnToProduction() {
                environment.setTo(DefaultMode.class);
            }

            @Test
            @DisplayName("throwing an `IllegalStateException` if not configured")
            void throwsIfNotConfigured() {
                assertThrows(IllegalStateException.class,
                             () -> serverEnvironment().storageFactory());
            }

            @Test
            @DisplayName("return configured `StorageFactory`")
            void productionFactory() {
                StorageFactory factory = InMemoryStorageFactory.newInstance();
                under(DefaultMode.class).use(factory);
                assertDelegateIs(factory);
            }

            @Test
            @DisplayName("return `InMemoryStorageFactory` under Tests")
            void testsFactory() {
                environment.setTo(Tests.class);

                var factory = serverEnvironment().storageFactory();
                assertThat(factory)
                        .isInstanceOf(SystemAwareStorageFactory.class);
                var delegate = systemAwareFactory().delegate();
                assertThat(delegate)
                        .isInstanceOf(InMemoryStorageFactory.class);
            }
        }

        @Nested
        @DisplayName("`Tests`")
        class ForTests {

            @Test
            @DisplayName("wrapping `SystemAwareStorageFactory` over the passed instance")
            void getSet() {
                StorageFactory factory = new MemoizingStorageFactory();
                under(Tests.class).use(factory);
                assertDelegateIs(factory);
            }
        }

        @Nested
        @DisplayName("a custom environment")
        class ForCustom {

            @BeforeEach
            void setToLocal() {
                environment.setTo(Local.class);
                Local.enable();
            }

            @Test
            @DisplayName("throwing an `IllegalStateException` if not set")
            void illegalState() {
                assertThrows(IllegalStateException.class,
                             () -> serverEnvironment().storageFactory());
            }

            @Test
            @DisplayName("returning a configured wrapped instance")
            void returnConfiguredStorageFactory() {
                var inMemory = InMemoryStorageFactory.newInstance();
                under(Local.class).use(inMemory);

                assertDelegateIs(inMemory);
            }
        }

        @Test
        @DisplayName("via a function")
        void viaFn() {
            StorageFactory factory = new MemoizingStorageFactory();
            var fn = new ReturnValue<>(factory);

            under(Tests.class).useStorageFactory(fn);

            assertDelegateIs(factory);
            assertThat(fn.typePassed())
                    .isEqualTo(Tests.class);
        }
    }

    /**
     * Stub implementation of {@code TransportFactory} that delegates all the calls
     * to {@code InMemoryTransportFactory}.
     */
    static class StubTransportFactory implements TransportFactory {

        private final TransportFactory delegate = InMemoryTransportFactory.newInstance();

        @Override
        public Publisher createPublisher(ChannelId id) {
            return delegate.createPublisher(id);
        }

        @Override
        public Subscriber createSubscriber(ChannelId id) {
            return delegate.createSubscriber(id);
        }

        @Override
        public boolean isOpen() {
            return delegate.isOpen();
        }

        @Override
        public void close() {
            delegate.close();
        }
    }
}
