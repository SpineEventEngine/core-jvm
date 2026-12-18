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

import io.spine.client.Query;
import io.spine.server.test.shared.EmptyAggregate;
import io.spine.testing.client.TestActorRequestFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.spine.testing.TestValues.nullRef;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("`QueryOperation` should")
class QueryOperationTest {

    @Test
    @DisplayName("reject `null` input")
    void rejectNullInput() {
        Query nullQuery = nullRef();
        assertThrows(NullPointerException.class,
                     () -> new QueryOperation(nullQuery) {
                         @Override
                         public void run() {
                             // Do nothing;
                         }
                     });
    }

    @Test
    @DisplayName("return query")
    void returnQuery() {
        var query = Query.getDefaultInstance();

        var op = new QueryOperation(query) {
            @Override
            public void run() {
                // Do nothing.
            }
        };

        assertEquals(query, op.query());
    }

    @Test
    @DisplayName("return query ID")
    void returnQueryId() {
        var factory = new TestActorRequestFactory(getClass()).query();
        var query = factory.all(EmptyAggregate.class);
        var id = query.getId();
        var op = new QueryOperation(query) {
            @Override
            public void run() {
                // Do nothing.
            }
        };
        assertEquals(id, op.queryId());
    }
}
