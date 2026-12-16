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

import io.spine.base.Time;
import io.spine.client.Query;
import io.spine.client.QueryId;
import io.spine.client.ResponseFormat;
import io.spine.client.Target;
import io.spine.core.ActorContext;
import io.spine.core.UserId;
import io.spine.server.stand.given.MenuRepository;
import io.spine.test.stand.Menu;
import io.spine.type.TypeName;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.spine.base.Identifier.newUuid;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("`QueryValidator` should")
class QueryValidatorTest {

    @Test
    @DisplayName("now allow `limit` without `order_by`")
    void limit() {
        var format = ResponseFormat.newBuilder()
                .setLimit(42)
                .build();
        var query = Query.newBuilder()
                .setContext(buildActorContext())
                .setId(queryId())
                .setTarget(buildTarget())
                .setFormat(format)
                .build();
        var typeRegistry = InMemoryTypeRegistry.newInstance();
        typeRegistry.register(new MenuRepository());
        var validator = new QueryValidator(typeRegistry, /* refuseInternal = */ true);
        assertThrows(InvalidRequestException.class, () -> validator.validate(query));
    }

    private static ActorContext buildActorContext() {
        return ActorContext.newBuilder()
                .setActor(userId())
                .setTimestamp(Time.currentTime())
                .build();
    }

    private static Target buildTarget() {
        return Target.newBuilder()
                .setIncludeAll(true)
                .setType(TypeName.of(Menu.class).value())
                .build();
    }

    private static QueryId queryId() {
        return QueryId.newBuilder().setValue(newUuid()).build();
    }

    private static UserId userId() {
        return UserId.newBuilder().setValue(newUuid()).build();
    }
}
