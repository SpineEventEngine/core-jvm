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

package io.spine.testing.core.given;

import io.spine.core.UserId;
import io.spine.testing.UtilityClassTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

@DisplayName("`GivenUserId` should")
class GivenUserIdTest extends UtilityClassTest<GivenUserId> {

    GivenUserIdTest() {
        super(GivenUserId.class);
    }

    @Test
    @DisplayName("create `UserId` by string")
    void createByString() {
        var testIdString = "12345";
        var userId = GivenUserId.of(testIdString);

        var expected = UserId.newBuilder()
                .setValue(testIdString)
                .build();

        assertEquals(expected, userId);
    }

    @Test
    @DisplayName("create new UUID-based `UserId`")
    void createNewUuidBased() {
        assertFalse(GivenUserId.newUuid()
                               .getValue()
                               .isEmpty());
    }

    @Test
    @DisplayName("create test value by test suite class")
    void byClass() {
        assertEquals(getClass().getSimpleName(), GivenUserId.byTestClass(getClass()).getValue());
    }
}
