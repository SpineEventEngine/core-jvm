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

import java.lang.reflect.Constructor;

/**
 * Base interface for objects that can create entities.
 *
 * @param <E>
 *         the type of produced entities
 */
public interface EntityFactory<E extends Entity<?, ?>> {

    /**
     * Creates a new entity with the passed construction argument.
     *
     * <p>Implementations may pass the passed object to the constructor,
     * or use this object (or its properties) as arguments for the methods called after
     * the resulting object is constructed.
     */
    E create(Object constructionArgument);

    /**
     * Obtains the constructor used by the factory.
     */
    Constructor<E> constructor();
}
