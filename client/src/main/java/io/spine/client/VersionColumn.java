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

import io.spine.core.Version;

/**
 * A column of an entity holding the entity version.
 *
 * <p>Extends the client-side query language to provide an ability to query entities
 * by their versions.
 *
 * <pre>
 *  Query query =
 *        ReportView.query()
 *                    // ...
 *                  .where(Version.is(), previousVersion)
 *                  .build(...);
 *  ... = execute(query);
 * </pre>
 *
 * <p>This type is a singleton.
 */
public final class VersionColumn extends EntityLifecycleColumn<Version> {

    private static final VersionColumn instance = new VersionColumn();

    /**
     * Creates an instance of this column.
     */
    @SuppressWarnings("DuplicateStringLiteralInspection")   /* Used in a different context. */
    private VersionColumn() {
        super("version");
    }

    /**
     * Returns a singleton instance of this type.
     */
    public static VersionColumn instance() {
        return instance;
    }

    /**
     * Returns a singleton instance of this type.
     *
     * <p>Serves as a more DSL-friendly alternative to {@link #instance() instance()}.
     */
    public static VersionColumn is() {
        return instance();
    }
}
