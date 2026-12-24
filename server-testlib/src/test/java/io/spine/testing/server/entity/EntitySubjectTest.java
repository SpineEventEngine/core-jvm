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

package io.spine.testing.server.entity;

import com.google.common.truth.Subject;
import io.spine.server.entity.Entity;
import io.spine.testing.SubjectTest;
import io.spine.testing.server.entity.given.TestEntity;
import io.spine.testing.server.given.entity.TuProjectId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.spine.testing.TestValues.nullRef;

@DisplayName("`EntitySubject` should")
class EntitySubjectTest extends SubjectTest<EntitySubject, Entity<?, ?>> {

    @Override
    protected Subject.Factory<EntitySubject, Entity<?, ?>> subjectFactory() {
        return EntitySubject.entities();
    }

    @Test
    @DisplayName("fail to check flags if entity is `null`")
    void flags() {
        expectSomeFailure(whenTesting -> whenTesting.that(null).archivedFlag());
        expectSomeFailure(whenTesting -> whenTesting.that(null).deletedFlag());
    }

    @Test
    @DisplayName("fail to check state if entity is `null`")
    void state() {
        expectSomeFailure(whenTesting -> whenTesting.that(null).hasStateThat());
    }

    @Test
    @DisplayName("check that the entity does not exist")
    void doesNotExist() {
        assertWithSubjectThat(nullRef()).doesNotExist();
        expectSomeFailure(whenTesting -> whenTesting.that(null).exists());
    }

    @Test
    @DisplayName("check that the entity exists")
    void exists() {
        Entity<?, ?> entity = new TestEntity(id("42"));
        assertWithSubjectThat(entity).exists();
        expectSomeFailure(whenTesting -> whenTesting.that(entity).doesNotExist());
    }

    private static TuProjectId id(String value) {
        return TuProjectId.newBuilder()
                          .setValue(value)
                          .build();
    }
}
