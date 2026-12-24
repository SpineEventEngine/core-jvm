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

import com.google.common.testing.NullPointerTester;
import com.google.common.truth.Subject;
import io.spine.core.Version;
import io.spine.testing.SubjectTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.spine.testing.DisplayNames.NOT_ACCEPT_NULLS;
import static io.spine.testing.server.entity.EntityVersionSubject.assertEntityVersion;
import static io.spine.testing.server.entity.EntityVersionSubject.entityVersion;
import static io.spine.testing.server.entity.given.GivenEntityVersion.newerVersion;
import static io.spine.testing.server.entity.given.GivenEntityVersion.olderVersion;
import static io.spine.testing.server.entity.given.GivenEntityVersion.version;

@DisplayName("EntityVersionSubject should")
public class EntityVersionSubjectTest extends SubjectTest<EntityVersionSubject, Version> {

    @Test
    @DisplayName(NOT_ACCEPT_NULLS)
    void passNullToleranceCheck() {
        new NullPointerTester()
                .testAllPublicInstanceMethods(assertEntityVersion(version()));
    }

    @Test
    @DisplayName("check if version is newer than the other version")
    void checkNewer() {
        assertWithSubjectThat(version())
                .isNewerThan(olderVersion());

        expectSomeFailure(whenTesting -> whenTesting.that(version())
                                                    .isNewerThan(newerVersion()));
    }

    @Test
    @DisplayName("check if version is newer or equal to the other version")
    void checkNewerOrEqual() {
        assertWithSubjectThat(version())
                .isNewerOrEqualTo(version());

        expectSomeFailure(whenTesting -> whenTesting.that(version())
                                                    .isNewerOrEqualTo(newerVersion()));
    }

    @Test
    @DisplayName("check if version is older than the other version")
    void checkOlder() {
        assertWithSubjectThat(version())
                .isOlderThan(newerVersion());

        expectSomeFailure(whenTesting -> whenTesting.that(version())
                                                    .isOlderThan(olderVersion()));
    }

    @Test
    @DisplayName("check if version is older or equal to the other version")
    void checkOlderOrEqual() {
        assertWithSubjectThat(version())
                .isOlderOrEqualTo(version());

        expectSomeFailure(whenTesting -> whenTesting.that(version())
                                                    .isOlderOrEqualTo(olderVersion()));
    }

    @Override
    protected Subject.Factory<EntityVersionSubject, Version> subjectFactory() {
        return entityVersion();
    }
}
