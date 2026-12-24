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

import com.google.common.collect.ImmutableList;
import io.spine.base.EntityState;
import io.spine.query.EntityQuery;

/**
 * Fetches the results of the specified {@link EntityQuery}.
 *
 * @param <S>
 *         the type of the queried entity states
 */
final class QueryRequest<S extends EntityState<?>> extends ClientRequestBase {

    /** The type of entities returned by the request. */
    private final Class<S> entityStateType;

    /** The query to run. */
    private final EntityQuery<?, S, ?> entityQuery;

    /**
     * Transforms the {@link EntityQuery} to the Proto {@link Query} in order
     * to send it over the wire.
     */
    private final EntityQueryToProto transformer;

    /**
     * Creates an instance of the request based on the passed parent {@code ClientRequest},
     * for the given {@code EntityQuery}.
     */
    QueryRequest(ClientRequest parent, EntityQuery<?, S, ?> query) {
        super(parent);
        this.entityQuery = query;
        this.entityStateType = query.subject()
                                    .recordType();
        var factory = client().requestOf(user()).query();
        this.transformer = EntityQueryToProto.transformWith(factory);
    }

    /**
     * Executes and obtains results of the query.
     */
    ImmutableList<S> run() {
        var query = transformer.apply(entityQuery);
        var result = client().read(query, entityStateType);
        return result;
    }
}
