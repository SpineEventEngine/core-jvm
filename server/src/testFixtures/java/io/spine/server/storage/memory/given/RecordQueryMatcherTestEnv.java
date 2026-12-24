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

package io.spine.server.storage.memory.given;

import io.spine.query.RecordQuery;
import io.spine.query.RecordQueryBuilder;
import io.spine.query.Subject;
import io.spine.test.storage.StgProject;
import io.spine.test.storage.StgProjectId;

/**
 * The test environment for {@link io.spine.server.storage.memory.RecordQueryMatcher} tests.
 */
@SuppressWarnings("BadImport")       // `create` looks fine in this context.
public final class RecordQueryMatcherTestEnv {

    /** Prevents instantiation of this test env class. */
    private RecordQueryMatcherTestEnv() {
    }

    /**
     * Creates an empty {@code Subject} for the {@code StgProject}.
     */
    public static Subject<StgProjectId, StgProject> recordSubject() {
        return RecordQuery.newBuilder(StgProjectId.class, StgProject.class)
                .build()
                .subject();
    }

    /**
     * Creates a {@code Subject} for the {@code EntityRecord} with the given ID.
     */
    public static Subject<StgProjectId, StgProject> recordSubject(StgProjectId id) {
        return RecordQuery.newBuilder(parameterizedClsOf(id), StgProject.class)
                .id().is(id)
                .build()
                .subject();
    }

    @SuppressWarnings("unchecked" /* As per the declaration. */)
    private static <I> Class<I> parameterizedClsOf(I id) {
        return (Class<I>) id.getClass();
    }

    /**
     * Creates a new query builder targeting stored {@code StgProject} instances.
     */
    public static RecordQueryBuilder<StgProjectId, StgProject> newQueryBuilder() {
        return RecordQuery.newBuilder(StgProjectId.class, StgProject.class);
    }
}
