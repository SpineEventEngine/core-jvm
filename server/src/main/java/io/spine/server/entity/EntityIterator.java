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

import io.spine.base.Identifier;

import java.util.Iterator;

import static io.spine.util.Exceptions.newIllegalStateException;

/**
 * An iterator of all entities from the storage.
 *
 * <p>This iterator does not allow removal.
 *
 * @param <I>
 *         the type of entity identifiers
 * @param <E>
 *         the type of entities
 */
final class EntityIterator<I, E extends Entity<I, ?>> implements Iterator<E> {

    private final Repository<I, E> repository;
    private final Iterator<I> index;

    EntityIterator(Repository<I, E> repository) {
        this.repository = repository;
        this.index = repository.storage()
                               .index();
    }

    @Override
    public boolean hasNext() {
        var result = index.hasNext();
        return result;
    }

    @Override
    public E next() {
        var id = index.next();
        var loaded = repository.find(id);
        if (loaded.isEmpty()) {
            var idStr = Identifier.toString(id);
            throw newIllegalStateException("Unable to load entity with ID: `%s`.", idStr);
        }

        var entity = loaded.get();
        return entity;
    }
}
