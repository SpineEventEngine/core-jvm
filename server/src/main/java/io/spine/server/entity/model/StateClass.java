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

package io.spine.server.entity.model;

import com.google.protobuf.Message;
import io.spine.annotation.Internal;
import io.spine.base.EntityState;
import io.spine.server.entity.Entity;
import io.spine.server.type.EventClass;
import io.spine.system.server.event.EntityStateChanged;
import io.spine.type.MessageClass;

import java.io.Serial;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.type.MessageExtsKt.isInternal;

/**
 * A class of an {@linkplain Entity#state() entity state}.
 *
 * @param <I> the type of entity identifiers
 */
public final class StateClass<I> extends MessageClass<EntityState<?>> {

    @Serial
    private static final long serialVersionUID = 0L;
    private static final EventClass UPDATE_EVENT = EventClass.from(EntityStateChanged.class);

    private StateClass(Class<? extends EntityState<?>> value) {
        super(value);
    }

    /**
     * Obtains the class of the state of the given entity.
     */
    public static <I> StateClass<I> of(Entity<I, ?> entity) {
        checkNotNull(entity);
        var state = entity.state();
        return of(state);
    }

    /**
     * Creates an instance of {@code StateClass} from the class of the given message.
     */
    public static <I> StateClass<I> of(EntityState<I> state) {
        checkNotNull(state);
        Class<? extends EntityState<I>> value = typedWithGeneric(state.getClass());
        return from(value);
    }

    /**
     * Creates an instance of {@code StateClass} from the given class.
     */
    public static <I> StateClass<I> from(Class<? extends EntityState<I>> value) {
        checkNotNull(value);
        return new StateClass<>(value);
    }

    /**
     * Creates an instance of {@code StateClass} from the given class.
     *
     * @apiNote Use this method instead of a {@linkplain #from(Class) parameterized one}
     *         when the generic parameter {@code I} is unknown
     */
    @SuppressWarnings({"rawtypes", "unchecked"})    // see API note
    public static StateClass<?> of(Class<? extends EntityState> value) {
        checkNotNull(value);
        return new StateClass(value);
    }

    @Override
    public Class<? extends EntityState<I>> value() {
        return typedWithGeneric(super.value());
    }

    public <P> Class<? extends EntityState<P>> typedValue() {
        return typedWithGeneric(super.value());
    }

    /**
     * Obtains the built-in class of events emitted when an entity state is updated.
     */
    public static EventClass updateEvent() {
        return UPDATE_EVENT;
    }

    /**
     * Tells if the given class is an entity state internal to its Bounded Context.
     *
     * <p>Neither other contexts nor clients see such a state.
     *
     * @return {@code false} for a class that is not an entity state
     */
    @Internal
    public static boolean isInternalState(Class<? extends Message> cls) {
        return isState(cls) && isInternal(cls);
    }

    /**
     * Tells if the given class is an entity state that is not internal to
     * its Bounded Context.
     *
     * @return {@code false} for a class that is not an entity state
     */
    @Internal
    public static boolean isExposedState(Class<? extends Message> cls) {
        return isState(cls) && !isInternal(cls);
    }

    private static boolean isState(Class<? extends Message> cls) {
        return EntityState.class.isAssignableFrom(cls);
    }

    @SuppressWarnings("unchecked")    // See usages; ensured by the `I` declaration of the class.
    private static <P> Class<? extends EntityState<P>> typedWithGeneric(Class<?> value) {
        return (Class<? extends EntityState<P>>) value;
    }
}
