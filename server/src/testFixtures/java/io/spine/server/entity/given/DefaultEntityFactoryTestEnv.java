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

package io.spine.server.entity.given;

import io.spine.server.entity.AbstractEntity;
import io.spine.server.entity.AbstractEntityRepository;
import io.spine.server.given.groups.GroupId;
import io.spine.server.given.groups.GroupName;
import io.spine.test.entity.Project;
import io.spine.test.entity.ProjectId;

public class DefaultEntityFactoryTestEnv {

    /** Prevents instantiation of this utility class. */
    private DefaultEntityFactoryTestEnv() {
    }

    /** A test entity class that is not versionable. */
    public static class TestEntity1 extends AbstractEntity<ProjectId, Project> {
        private TestEntity1(ProjectId id) {
            super(id);
        }
    }

    /** A test repository. */
    public static class TestRepository1
            extends AbstractEntityRepository<ProjectId, TestEntity1, Project> {
    }

    /** Another entity with the same ID and different state. */
    public static class TestEntity2 extends AbstractEntity<GroupId, GroupName> {
        protected TestEntity2(GroupId id) {
            super(id);
        }
    }

    /** A repository for {@link TestEntity2}. */
    public static class TestRepository2
            extends AbstractEntityRepository<GroupId, TestEntity2, GroupName> {
    }
}
