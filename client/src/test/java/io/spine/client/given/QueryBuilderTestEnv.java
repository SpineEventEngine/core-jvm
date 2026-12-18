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

package io.spine.client.given;

import io.spine.base.EntityState;
import io.spine.client.OrderBy;
import io.spine.test.client.TestEntity;
import io.spine.type.TypeName;

public class QueryBuilderTestEnv {

    public static final Class<? extends EntityState<?>> TEST_ENTITY_TYPE = TestEntity.class;
    public static final TypeName TEST_ENTITY_TYPE_NAME = TypeName.of(TEST_ENTITY_TYPE);
    public static final String SECOND_FIELD = "second_field";
    public static final String FIRST_FIELD = "first_field";

    /** Prevents instantiation of this test environment class. */
    private QueryBuilderTestEnv() {
    }

    public static OrderBy orderBy(String column, OrderBy.Direction direction) {
        return OrderBy.newBuilder()
                      .setColumn(column)
                      .setDirection(direction)
                      .build();
    }
}
