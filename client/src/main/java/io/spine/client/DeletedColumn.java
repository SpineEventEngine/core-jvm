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

package io.spine.client;

/**
 * A column of an entity, which tells if it is deleted.
 *
 * <p>This type is an extension of the client-side query language, allowing filtering of queried
 * entities for deleted/non-deleted items.
 *
 * <pre>
 *  Query query =
 *      SomeProjection.query()
 *                    // ...
 *                    .where(DeletedColumn.is(), true)   // Only include deleted.
 *                    .build(...);
 *  ... result = execute(query);
 * </pre>
 *
 * <p>This type is a singleton.
 */
public final class DeletedColumn extends EntityLifecycleColumn<Boolean> {

    private static final DeletedColumn instance = new DeletedColumn();

    /**
     * Creates an instance of this column.
     */
    @SuppressWarnings("DuplicateStringLiteralInspection")   /* Used in a different context. */
    private DeletedColumn() {
        super("deleted");
    }

    /**
     * Returns a singleton instance of this type.
     */
    public static DeletedColumn instance() {
        return instance;
    }

    /**
     * Returns a singleton instance of this type.
     *
     * <p>Serves as a more DSL-friendly alternative to {@link #instance() instance()}.
     */
    public static DeletedColumn is() {
        return instance();
    }
}
