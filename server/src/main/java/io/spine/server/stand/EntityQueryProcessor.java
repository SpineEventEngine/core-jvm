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

package io.spine.server.stand;

import com.google.common.collect.ImmutableCollection;
import io.spine.client.EntityStateWithVersion;
import io.spine.client.Query;
import io.spine.client.ResponseFormat;
import io.spine.server.entity.EntityRecord;
import io.spine.server.entity.QueryableRepository;

import java.util.Iterator;

import static com.google.common.collect.ImmutableList.toImmutableList;
import static com.google.common.collect.Streams.stream;
import static io.spine.validation.Validate.check;

/**
 * Processes the queries targeting {@link io.spine.server.entity.Entity Entity} objects.
 */
class EntityQueryProcessor implements QueryProcessor {

    private final QueryableRepository<?, ?> repository;

    EntityQueryProcessor(QueryableRepository<?, ?> repository) {
        this.repository = repository;
    }

    @Override
    public ImmutableCollection<EntityStateWithVersion> process(Query query) {
        check(query);
        // Specifically check the target until Validation generates code
        // for `(validate)` field option.
        // See: https://github.com/SpineEventEngine/validation/issues/59
        check(query.getTarget());
        var entities = query.all()
                       ? loadAll(query.responseFormat())
                       : loadByQuery(query);
        var result = stream(entities)
                .map(EntityQueryProcessor::toEntityState)
                .collect(toImmutableList());
        return result;
    }

    private Iterator<EntityRecord> loadByQuery(Query query) {
        var entities = repository.findRecords(query.filters(), query.responseFormat());
        return entities;
    }

    private Iterator<EntityRecord> loadAll(ResponseFormat format) {
        var entities = repository.findRecords(format);
        return entities;
    }

    private static EntityStateWithVersion toEntityState(EntityRecord record) {
        var result = EntityStateWithVersion.newBuilder()
                .setState(record.getState())
                .setVersion(record.getVersion())
                .build();
        return result;
    }
}
