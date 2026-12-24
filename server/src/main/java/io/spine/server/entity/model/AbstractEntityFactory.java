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

import com.google.errorprone.annotations.concurrent.LazyInit;
import io.spine.server.entity.Entity;
import io.spine.server.entity.EntityFactory;
import io.spine.server.model.ModelError;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;

import java.lang.reflect.Constructor;
import java.util.Objects;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Abstract base for entity factories.
 *
 * @param <E>
 *         the type of produced entities
 */
public abstract class AbstractEntityFactory<E extends Entity<?, ?>> implements EntityFactory<E>  {

    /** The class of entities this factory creates. */
    private final Class<E> entityClass;

    /** The class of entity identifiers. */
    private final Class<?> idClass;

    /**
     * The constructor for entities of this class.
     *
     * <p>If the entity class has multiple constructors, this one points to the one that
     * accepts one parameter.
     *
     * @see #constructor()
     */
    @LazyInit
    @SuppressWarnings("Immutable") // effectively
    private volatile @MonotonicNonNull Constructor<E> constructor;

    protected AbstractEntityFactory(Class<E> entityClass) {
        checkNotNull(entityClass);
        this.idClass = EntityClass.idClass(entityClass);
        this.entityClass = entityClass;
    }

    /**
     * Obtains the class of entities created by the factory.
     */
    protected final Class<E> entityClass() {
        return entityClass;
    }

    /**
     * Obtains the class of identifiers of entities that this factory creates.
     */
    protected final Class<?> idClass() {
        return idClass;
    }

    @Override
    @SuppressWarnings("SynchronizeOnThis") // Double-check idiom for lazy init.
    public final Constructor<E> constructor() {
        var result = constructor;
        if (result == null) {
            synchronized (this) {
                result = constructor;
                if (result == null) {
                    constructor = findConstructor();
                    result = constructor;
                }
            }
        }
        return result;
    }

    /**
     * Obtains the constructor for the entity class.
     *
     * @throws ModelError if the entity class does not have the required constructor
     */
    protected abstract Constructor<E> findConstructor();

    @Override
    public int hashCode() {
        return Objects.hash(idClass, entityClass);
    }

    @Override
    public boolean equals(Object obj) {
        return (this == obj)
                || ((obj instanceof AbstractEntityFactory<?> other)
                        && Objects.equals(this.idClass, other.idClass)
                        && Objects.equals(this.entityClass, other.entityClass));
    }
}
