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

package io.spine.server.bus;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import com.google.errorprone.annotations.CheckReturnValue;
import com.google.protobuf.Message;
import io.spine.annotation.Internal;
import io.spine.core.Signal;
import io.spine.server.BoundedContext;
import io.spine.server.type.SignalEnvelope;
import io.spine.system.server.SystemWriteSide;
import io.spine.type.MessageClass;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.server.model.Classes.sourceName;
import static java.lang.String.format;
import static java.util.Optional.ofNullable;

/**
 * The implementation base for the bus builders.
 *
 * @param <E>
 *         the type of {@link SignalEnvelope} posted by the bus
 * @param <T>
 *         the type of {@link Signal} posted by the bus
 * @param <B>
 *         the own type of the builder
 * @param <C>
 *         the type of the messages transmitted by the bus
 * @param <D>
 *         the type of the dispatchers expected for the bus
 */
@Internal
public abstract class BusBuilder<B extends BusBuilder<B, T, E, C, D>,
                                 T extends Signal<?, ?, ?>,
                                 E extends SignalEnvelope<?, T, ?>,
                                 C extends MessageClass<? extends Message>,
                                 D extends MessageDispatcher<C, E>> {

    private final List<BusFilter<E>> filters = new ArrayList<>();
    private final Set<Listener<E>> listeners = new HashSet<>();

    private @Nullable SystemWriteSide systemWriteSide;
    private @MonotonicNonNull BoundedContext context;

    /**
     * Creates a new instance of the bus builder.
     */
    protected BusBuilder() {
    }

    /**
     * Adds the given {@linkplain BusFilter filter} to the builder.
     *
     * <p>The order of appending the filters to the builder is the order of the filters in
     * the resulting bus.
     *
     * @param filter the filter to add
     */
    @CanIgnoreReturnValue
    public final B appendFilter(BusFilter<E> filter) {
        checkNotNull(filter);
        filters.add(filter);
        return self();
    }

    /**
     * Obtains the filters added to this builder by the time of the call.
     *
     * @see #appendFilter(BusFilter)
     */
    public final Iterable<BusFilter<E>> filters() {
        return ImmutableList.copyOf(filters);
    }

    /**
     * Adds a listener of the message posted to the bus being built.
     *
     * <p>When a message is posted to the bus, the listeners are notified before invoking filters.
     *
     * <p>If an exception is thrown by a {@linkplain Consumer#accept(Object) listener code}, it
     * will be ignored by the bus.
     */
    @CanIgnoreReturnValue
    public final B addListener(Listener<E> listener) {
        checkNotNull(listener);
        listeners.add(listener);
        return self();
    }

    /**
     * Removes the listener. If the listener was not added before, the method has no effect.
     */
    @CanIgnoreReturnValue
    public final B removeListener(Listener<E> listener) {
        checkNotNull(listener);
        listeners.remove(listener);
        return self();
    }

    /**
     * Obtains an immutable set of listeners added to the builder by the time of the call.
     */
    public final Set<Listener<E>> listeners() {
        return ImmutableSet.copyOf(listeners);
    }

    @Internal
    @CanIgnoreReturnValue
    public B injectContext(BoundedContext context) {
        this.context = context;
        return self();
    }

    protected final BoundedContext context() {
        return checkNotNull(
                context,
                "%s does not have BoundedContext assigned." +
                        " Please call `injectContext(BoundedContext)`.",
                sourceName(getClass())
        );
    }

    /**
     * Injects the {@link SystemWriteSide} of the Bounded Context to which the built bus belongs.
     *
     * @apiNote This method is {@link Internal} to the framework. The name of the method starts
     *          with the {@code inject} prefix so that this method does not appear in an
     *          auto-complete hint for the {@code set} prefix.
     */
    @Internal
    @CanIgnoreReturnValue
    public B injectSystem(SystemWriteSide writeSide) {
        this.systemWriteSide = checkNotNull(writeSide);
        return self();
    }

    /**
     * Checks whether the {@link SystemWriteSide} has been set.
     *
     * @return {@code true} if the system write side was set, {@code false} otherwise
     */
    @Internal
    public boolean hasSystem() {
        return systemWriteSide != null;
    }

    /**
     * Obtains the {@link SystemWriteSide} set in the builder.
     *
     * @return the system write side
     * @throws NullPointerException if the system write side was not set
     */
    @Internal
    public SystemWriteSide getSystem() {
        return checkNotNull(systemWriteSide);
    }

    /**
     * Same as {@link #getSystem()} but throws a custom exception, instead of
     * the {@code NullPointerException}, if the system is not set.
     */
    @Internal
    public SystemWriteSide ensureSystem() throws IllegalStateException {
        if (!hasSystem()) {
            throw Exceptions.systemNotSet();
        }
        return getSystem();
    }

    /**
     * Obtains a {@link SystemWriteSide} set in the builder.
     *
     * @deprecated Use {@link #getSystem()} and {@link #hasSystem()} instead.
     */
    @Deprecated
    @Internal
    public Optional<SystemWriteSide> system() {
        return ofNullable(systemWriteSide);
    }

    protected abstract DispatcherRegistry<C, E, D> newRegistry();

    /**
     * Creates a new instance of {@code Bus} with the set parameters.
     *
     * <p>It is recommended to specify the exact resulting type of the bus in the return type
     * when overriding this method.
     */
    @CheckReturnValue
    public abstract Bus<?, E, ?, ?> build();

    /**
     * Returns {@code this} reference to avoid redundant casts.
     */
    protected abstract B self();

    /**
     * Verifies if required fields of a {@link BusBuilder} are set.
     */
    private static final class Exceptions {

        private static final String SYSTEM_METHOD = "injectSystem";

        /** Prevents instantiation of this utility class. */
        private Exceptions() {
        }

        private static IllegalStateException systemNotSet() {
            return newException(SystemWriteSide.class, SYSTEM_METHOD);
        }

        private static IllegalStateException newException(Class<?> fieldClass, String setterName) {
            var errorMessage = format(
                    "`%s` must be set. Please call `%s()`.", fieldClass.getSimpleName(), setterName
            );
            return new IllegalStateException(errorMessage);
        }
    }
}
