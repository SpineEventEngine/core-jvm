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

package io.spine.server.storage;

import io.spine.core.Event;
import io.spine.server.delivery.ShardIndex;
import io.spine.server.delivery.ShardSessionRecord;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;

/**
 * Verifies that the storage libraries, written in Java, can call {@link FrameworkRecords}
 * as a utility class.
 */
@DisplayName("`FrameworkRecords` should be usable from Java")
class FrameworkRecordsJavaSpec {

    @Test
    @DisplayName("telling the framework records by their specification")
    void includes() {
        var spec = new RecordSpec<>(ShardIndex.class, ShardSessionRecord.class,
                                    ShardSessionRecord::getIndex);
        assertThat(FrameworkRecords.includes(spec)).isTrue();
    }

    @Test
    @DisplayName("telling the framework types")
    void isFrameworkType() {
        assertThat(FrameworkRecords.isFrameworkType(Event.class)).isTrue();
    }
}
