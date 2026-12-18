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
 * A column of an entity, which tells if an entity is archived.
 *
 * <p>The sole purpose of this type is to provide an extension for the client-side query language,
 * allowing querying for archived/non-archived entities.
 *
 * <pre>
 *  Query query =
 *      MyProjection.query()
 *                  // ...
 *                  .where(ArchivedColumn.is(), true)   // Only include archived.
 *                  .build(...);
 *  ... result = execute(query);
 * </pre>
 *
 * <p>This type is a singleton.
 */
public final class ArchivedColumn extends EntityLifecycleColumn<Boolean> {

    private static final ArchivedColumn instance = new ArchivedColumn();

    /**
     * Creates an instance of this column.
     */
    @SuppressWarnings("DuplicateStringLiteralInspection")   /* Used in a different context. */
    private ArchivedColumn() {
        super("archived");
    }

    /**
     * Returns a singleton instance of this type.
     */
    public static ArchivedColumn instance() {
        return instance;
    }

    /**
     * Returns a singleton instance of this type.
     *
     * <p>Serves as a more DSL-friendly alternative to {@link #instance() instance()}.
     */
    public static ArchivedColumn is() {
        return instance();
    }
}
