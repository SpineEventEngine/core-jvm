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

import io.spine.test.client.TestEntity;
import io.spine.type.KnownTypes;
import io.spine.validation.NonValidated;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("`Query` should")
class QueryTest {

    private static final String TARGET_ENTITY_TYPE_NAME = "spine.test.queries.TestEntity";

    private static final KnownTypes knownTypes = KnownTypes.instance();

    @Test
    void knowTypeProto() {
        var files = knownTypes.fileNames();
        assertThat(files)
                .contains("google/protobuf/type.proto");
    }

    @Test
    void knowEnumValueType() {
        var types = knownTypes.typeNames();
        assertThat(types)
             .contains("google.protobuf.EnumValue");
    }

    @Test
    @DisplayName("obtain the type of a known query target")
    void returnTypeOfKnownTarget() {
        var target = Targets.allOf(TestEntity.class);
        var query = Query.newBuilder()
                .setTarget(target)
                .buildPartial();
        var type = query.targetType();
        assertNotNull(type);
        assertEquals(TARGET_ENTITY_TYPE_NAME, type.value());
    }

    @Test
    @DisplayName("throw `IllegalStateException` for unknown query target type")
    void throwErrorForUnknownType() {
        var target = Target.newBuilder()
                .setType("nonexistent/message.type")
                .setIncludeAll(true)
                .build();
        @NonValidated Query query = Query.newBuilder()
                .setTarget(target)
                .buildPartial();
        assertThrows(IllegalStateException.class, query::targetType);
    }
}
