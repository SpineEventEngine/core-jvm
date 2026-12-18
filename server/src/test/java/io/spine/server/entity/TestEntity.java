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

import io.spine.core.Version;
import io.spine.test.entity.Project;
import io.spine.test.entity.ProjectId;
import io.spine.testdata.Sample;

import static io.spine.base.Identifier.newUuid;

public class TestEntity
        extends AbstractEntity<ProjectId, Project> {

    static TestEntity newInstance(String id) {
        var result = new TestEntityBuilder()
                .setResultClass(TestEntity.class)
                .withId(newIdWith(id))
                .build();
        return result;
    }

    static TestEntity withState() {
        var result = new TestEntityBuilder()
                .setResultClass(TestEntity.class)
                .withId(newIdWith(newUuid()))
                .withState(Sample.messageOfType(Project.class))
                .withVersion(3)
                .build();
        return result;
    }

    static TestEntity withStateOf(TestEntity entity) {
        var result = new TestEntityBuilder()
                .setResultClass(TestEntity.class)
                .withId(entity.id())
                .withState(entity.state())
                .withVersion(entity.version()
                                   .getNumber())
                .build();
        return result;
    }

    private static ProjectId newIdWith(String value) {
        return ProjectId.newBuilder()
                        .setId(value)
                        .build();
    }

    private TestEntity(ProjectId id) {
        super(id);
    }

    // The following four methods widen the `protected` lifecycle members of
    // `AbstractEntity` to `public`, so that the Kotlin `EntitySpec` — which is not
    // a subclass and therefore cannot reach `protected` members — can exercise them.

    @Override
    public void setArchived(boolean archived) {
        super.setArchived(archived);
    }

    @Override
    public void setDeleted(boolean deleted) {
        super.setDeleted(deleted);
    }

    @Override
    public void checkNotArchived() {
        super.checkNotArchived();
    }

    @Override
    public void checkNotDeleted() {
        super.checkNotDeleted();
    }

    public static class TestEntityBuilder extends EntityBuilder<TestEntity, ProjectId, Project> {

        @Override
        protected void setState(TestEntity result, Project state, Version version) {
            // NoOp.
        }
    }
}
