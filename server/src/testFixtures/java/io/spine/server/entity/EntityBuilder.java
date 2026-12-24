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

package io.spine.server.entity;

import com.google.errorprone.annotations.CanIgnoreReturnValue;
import com.google.protobuf.Timestamp;
import io.spine.annotation.VisibleForTesting;
import io.spine.base.EntityState;
import io.spine.base.Identifier;
import io.spine.base.Time;
import io.spine.core.Version;
import io.spine.core.Versions;
import io.spine.server.entity.model.EntityClass;
import io.spine.testing.ReflectiveBuilder;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;

import java.lang.reflect.Constructor;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;
import static io.spine.server.entity.model.EntityClass.asEntityClass;

/**
 * Utility class for building entities for tests.
 *
 * @param <E> the type of the entity to build
 * @param <I> the type of the entity identifier
 * @param <S> the type of the entity state
 */
@VisibleForTesting
public abstract class EntityBuilder<E extends AbstractEntity<I, S>, I, S extends EntityState<I>>
        extends ReflectiveBuilder<E> {

    /**
     * The class of the entity to build.
     *
     * <p>Is null until {@link #setResultClass(Class)} is called.
     */
    private @MonotonicNonNull EntityClass<E> entityClass;

    /** The ID of the entity. If not set, a value default to the type will be used. */
    private @MonotonicNonNull I id;

    /** The entity state. If not set, a default instance will be used. */
    private @MonotonicNonNull S state;

    /** The entity version. Or zero if not set. */
    private int version;

    /** The entity timestamp or {@code null} if not set. */
    private @MonotonicNonNull Timestamp whenModified;

    /**
     * Creates new instance of the builder.
     */
    protected EntityBuilder() {
        super();
        // Have the constructor for finding usages easier.
    }

    @CanIgnoreReturnValue
    @Override
    public EntityBuilder<E, I, S> setResultClass(Class<E> entityClass) {
        super.setResultClass(entityClass);
        this.entityClass = modelClassOf(entityClass);
        return this;
    }

    protected EntityClass<E> modelClassOf(Class<E> entityClass) {
        return asEntityClass(entityClass);
    }

    public EntityBuilder<E, I, S> withId(I id) {
        this.id = checkNotNull(id);
        return this;
    }

    public EntityBuilder<E, I, S> withState(S state) {
        this.state = checkNotNull(state);
        return this;
    }

    public EntityBuilder<E, I, S> withVersion(int version) {
        this.version = version;
        return this;
    }

    public EntityBuilder<E, I, S> modifiedOn(Timestamp whenModified) {
        this.whenModified = checkNotNull(whenModified);
        return this;
    }

    protected EntityClass<E> entityClass() {
        checkState(entityClass != null);
        return entityClass;
    }

    /** Returns the class of IDs used by entities. */
    @SuppressWarnings("unchecked") // The cast is protected by generic parameters of the builder.
    public Class<I> idClass() {
        return (Class<I>) entityClass().idClass();
    }

    private I createDefaultId() {
        return Identifier.defaultValue(idClass());
    }

    @Override
    public E build() {
        var id = id();
        var result = createEntity(id);
        var state = state();
        var timestamp = timestamp();

        var version = Versions.newVersion(this.version, timestamp);
        setState(result, state, version);
        return result;
    }

    protected abstract void setState(E result, S state, Version version);

    /**
     * Returns ID if it was previously set or default value if it was not.
     */
    protected I id() {
        return this.id != null
               ? this.id
               : createDefaultId();
    }

    /**
     * Returns state if it was set or the default value if it was not.
     */
    protected S state() {
        if (state != null) {
            return state;
        }
        checkNotNull(entityClass, "Entity class is not set");
        @SuppressWarnings("unchecked") // The cast is preserved by generic params of this class.
        var result = (S) entityClass.defaultState();
        return result;
    }

    /**
     * Returns timestamp if it was set or the default value if it was not.
     */
    protected Timestamp timestamp() {
        return this.whenModified != null
               ? this.whenModified
               : Time.currentTime();
    }

    @Override
    protected Constructor<E> constructor() {
        var constructor = entityClass().constructor();
        constructor.setAccessible(true);
        return constructor;
    }

    /**
     * Creates an empty entity instance.
     */
    protected E createEntity(I id) {
        var result = entityClass().create(id);
        return result;
    }
}
