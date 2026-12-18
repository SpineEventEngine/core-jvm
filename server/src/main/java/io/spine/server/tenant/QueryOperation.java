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

package io.spine.server.tenant;

import io.spine.annotation.Internal;
import io.spine.client.Query;
import io.spine.client.QueryId;

/**
 * A tenant-aware operation performed in response to a query.
 */
@Internal
public abstract class QueryOperation extends ActorRequestOperation {

    private final Query query;

    /**
     * Creates new instance of the operation.
     *
     * @param query the query in response to which the operation is performed.
     */
    protected QueryOperation(Query query) {
        super(query.getContext());
        this.query = query;
    }

    /**
     * Obtains the ID of the query.
     */
    protected QueryId queryId() {
        return query.getId();
    }

    /**
     * Obtains the query in response to which the operation is performed.
     */
    protected Query query() {
        return query;
    }
}
