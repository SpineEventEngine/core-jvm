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

package io.spine.server.storage.memory;

import com.google.common.testing.EqualsTester;
import com.google.common.testing.NullPointerTester;
import com.google.common.testing.SerializableTester;
import com.google.protobuf.DoubleValue;
import com.google.protobuf.Empty;
import com.google.protobuf.StringValue;
import com.google.protobuf.Timestamp;
import io.spine.core.BoundedContextName;
import io.spine.type.TypeName;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.spine.core.BoundedContextNames.newName;
import static io.spine.testing.DisplayNames.NOT_ACCEPT_NULLS;
import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("`StorageSpec` should")
@SuppressWarnings("deprecation") // Testing the deprecated class.
class StorageSpecTest {

    @Test
    @DisplayName(NOT_ACCEPT_NULLS)
    void passNullToleranceCheck() {
        new NullPointerTester()
                .setDefault(TypeName.class, TypeName.of(Empty.class))
                .setDefault(BoundedContextName.class, newName("default"))
                .testAllPublicStaticMethods(StorageSpec.class);
    }

    @Test
    @DisplayName("create new instances")
    void createNewInstances() {
        var bcName = newName(getClass().getName());
        var stateType = TypeName.of(StringValue.class);
        var idClass = Long.class;

        var spec = StorageSpec.of(bcName, stateType, idClass);

        assertEquals(bcName, spec.context());
        assertEquals(stateType, spec.entityStateType());
        assertEquals(idClass, spec.idClass());
    }

    @Test
    @DisplayName("provide `equals` based on values")
    void provideEquals() {
        var bcName = newName(getClass().getName());

        new EqualsTester()
                .addEqualityGroup(
                        StorageSpec.of(bcName, TypeName.of(StringValue.class), String.class),
                        StorageSpec.of(bcName, TypeName.of(StringValue.class), String.class))
                .addEqualityGroup(
                        StorageSpec.of(bcName, TypeName.of(Timestamp.class), Integer.class),
                        StorageSpec.of(bcName, TypeName.of(Timestamp.class), Integer.class))
                .addEqualityGroup(
                        StorageSpec.of(newName("AnotherContext"),
                                       TypeName.of(StringValue.class),
                                       String.class))
                .testEquals();
    }

    @Test
    @DisplayName("be serialized")
    void beSerialized() {
        SerializableTester.reserializeAndAssert(
                StorageSpec.of(newName(getClass().getSimpleName()),
                               TypeName.of(DoubleValue.class),
                               String.class));
    }
}
