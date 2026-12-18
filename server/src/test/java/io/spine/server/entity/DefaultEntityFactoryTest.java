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

package io.spine.server.entity;

import com.google.common.testing.EqualsTester;
import io.spine.server.entity.given.DefaultEntityFactoryTestEnv.TestEntity1;
import io.spine.server.entity.given.DefaultEntityFactoryTestEnv.TestEntity2;
import io.spine.server.entity.given.DefaultEntityFactoryTestEnv.TestRepository1;
import io.spine.server.entity.given.DefaultEntityFactoryTestEnv.TestRepository2;
import io.spine.server.given.groups.GroupId;
import io.spine.server.given.groups.GroupName;
import io.spine.test.entity.Project;
import io.spine.test.entity.ProjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("`DefaultEntityFactory` should")
class DefaultEntityFactoryTest {

    private EntityFactory<TestEntity1> entityFactory1;
    private EntityFactory<TestEntity2> entityFactory2;

    @BeforeEach
    void setUp() {
        RecordBasedRepository<ProjectId, TestEntity1, Project> r1 = new TestRepository1();
        RecordBasedRepository<GroupId, TestEntity2, GroupName> r2 = new TestRepository2();

        entityFactory1 = r1.entityFactory();
        entityFactory2 = r2.entityFactory();
    }

    @Test
    @DisplayName("support equality")
    void supportEquality() {
        RecordBasedRepository<ProjectId, TestEntity1, Project> anotherRepo = new TestRepository1();
        new EqualsTester()
                .addEqualityGroup(entityFactory1, anotherRepo.entityFactory())
                .addEqualityGroup(entityFactory2)
                .testEquals();
    }
}
