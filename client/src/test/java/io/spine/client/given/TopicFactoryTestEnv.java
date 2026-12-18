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

import io.spine.core.ActorContext;
import io.spine.test.client.TestEntity;
import io.spine.test.client.TestEntityId;
import io.spine.time.TimestampTemporal;
import io.spine.type.TypeName;

import static com.google.common.truth.Truth.assertThat;
import static com.google.common.truth.extensions.proto.ProtoTruth.assertThat;

public class TopicFactoryTestEnv {

    // See {@code client_requests.proto} for declaration.
    public static final Class<TestEntity> TEST_ENTITY_TYPE = TestEntity.class;
    public static final TypeName TARGET_ENTITY_TYPE_NAME = TypeName.of(TEST_ENTITY_TYPE);

    /** Prevents instantiation of this test environment class. */
    private TopicFactoryTestEnv() {
    }

    public static TestEntityId entityId(int idValue) {
        return TestEntityId.newBuilder()
                           .setValue(idValue)
                           .build();
    }

    public static void verifyContext(ActorContext expected, ActorContext actual) {
        assertThat(actual).ignoringFields(3 /* timestamp */)
                          .isEqualTo(expected);

        // It's impossible to get the same creation time for the `expected` value,
        //    so checking that the `actual` value is not later than `expected`.
        Comparable<TimestampTemporal> actualTemporal = TimestampTemporal.from(actual.getTimestamp());
        var expectedTimestamp = TimestampTemporal.from(expected.getTimestamp());
        assertThat(actualTemporal).isAtMost(expectedTimestamp);
    }
}
