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

import io.spine.core.Version;
import io.spine.server.storage.RecordWithColumns;
import io.spine.server.storage.given.GivenStorageProject.StgProjectColumns;
import io.spine.test.storage.StgProject;
import io.spine.test.storage.StgProjectId;
import org.jspecify.annotations.NonNull;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.base.Time.currentTime;
import static io.spine.core.Versions.newVersion;
import static io.spine.protobuf.AnyPacker.pack;
import static io.spine.server.storage.given.GivenStorageProject.newState;
import static io.spine.server.storage.given.GivenStorageProject.messageSpec;
import static io.spine.server.storage.memory.given.RecordQueryMatcherTestEnv.newQueryBuilder;
import static io.spine.server.storage.memory.given.RecordQueryMatcherTestEnv.recordSubject;
import static io.spine.testdata.Sample.messageOfType;
import static io.spine.testing.TestValues.nullRef;

@DisplayName("`RecordQueryMatcher` should")
class RecordQueryMatcherTest {

    @Test
    @DisplayName("match everything except `null` to empty query")
    void matchEverythingToEmpty() {
        var sampleSubject = recordSubject();
        var matcher = new RecordQueryMatcher<>(sampleSubject);

        assertThat(matcher.test(nullRef()))
                .isFalse();
        assertThat(matcher.test(asRecord(newState())))
                .isTrue();
    }

    @Test
    @DisplayName("match IDs")
    void matchIds() {
        var matchingId = messageOfType(StgProjectId.class);
        var nonMatchingId = messageOfType(StgProjectId.class);
        var subject = recordSubject(matchingId);

        var matcher = new RecordQueryMatcher<>(subject);
        var matching = newState(matchingId);
        var nonMatching = newState(nonMatchingId);
        var matchingRecord = asRecord(matching);
        var nonMatchingRecord = asRecord(nonMatching);
        assertThat(matcher.test(matchingRecord))
                .isTrue();
        assertThat(matcher.test(nonMatchingRecord))
                .isFalse();
    }

    @Test
    @DisplayName("match columns")
    void matchColumns() {
        var matchingState = newState();
        var matchingName = matchingState.getName();
        var query = newQueryBuilder().where(StgProjectColumns.name).is(matchingName).build();
        var matcher = new RecordQueryMatcher<>(query.subject());
        var matchingRecord = asRecord(matchingState);
        var nonMatching = newState();
        var nonMatchingRecord = asRecord(nonMatching);

        assertThat(matcher.test(matchingRecord))
                .isTrue();
        assertThat(matcher.test(nonMatchingRecord))
                .isFalse();
    }

    @NonNull
    private static RecordWithColumns<StgProjectId, StgProject> asRecord(StgProject state) {
        return RecordWithColumns.create(state, messageSpec());
    }

    @Test
    @DisplayName("match `Any` instances")
    void matchAnyInstances() {
        var matchingState = newState();
        var queryValue = pack(matchingState);
        var matchingRecord = asRecord(matchingState);
        var nonMatchingRecord = asRecord(newState());

        var query = newQueryBuilder()
                .where(StgProjectColumns.state_as_any).is(queryValue).build();
        var matcher = new RecordQueryMatcher<>(query);
        assertThat(matcher.test(matchingRecord))
                .isTrue();
        assertThat(matcher.test(nonMatchingRecord))
                .isFalse();
    }

    @Test
    @DisplayName("not match by wrong field name")
    void notMatchByWrongField() {
        var query = newQueryBuilder()
                .where(StgProjectColumns.random_non_stored_column).is("whatever")
                .build();
        var matcher = new RecordQueryMatcher<>(query);

        var recordWithColumns = asRecord(newState());
        assertThat(matcher.test(recordWithColumns))
                .isFalse();
    }

    @Test
    @DisplayName("match records by a `greater than` comparison on a `Version` column")
    void matchByVersionGreaterThan() {
        var query = newQueryBuilder()
                .where(StgProjectColumns.project_version).isGreaterThan(version(3))
                .build();
        var matcher = new RecordQueryMatcher<>(query);

        assertThat(matcher.test(asRecord(withVersion(5))))
                .isTrue();
        assertThat(matcher.test(asRecord(withVersion(2))))
                .isFalse();
    }

    @Test
    @DisplayName("match records by a `less than` comparison on a `Version` column")
    void matchByVersionLessThan() {
        var query = newQueryBuilder()
                .where(StgProjectColumns.project_version).isLessThan(version(3))
                .build();
        var matcher = new RecordQueryMatcher<>(query);

        assertThat(matcher.test(asRecord(withVersion(1))))
                .isTrue();
        assertThat(matcher.test(asRecord(withVersion(4))))
                .isFalse();
    }

    /**
     * Creates a project state with the given version number.
     *
     * <p>The {@code Version} type participates in the ordering comparison thanks to the
     * {@code (compare_by)} option applied to it, which orders versions by their number.
     */
    private static StgProject withVersion(int number) {
        return newState().toBuilder()
                .setProjectVersion(version(number))
                .build();
    }

    private static Version version(int number) {
        return newVersion(number, currentTime());
    }
}
