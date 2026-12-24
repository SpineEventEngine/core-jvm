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

package io.spine.server.storage.given;

import io.spine.server.ContextSpec;
import io.spine.server.storage.RecordSpec;
import io.spine.server.storage.RecordStorageUnderTest;
import io.spine.server.storage.StorageFactory;
import io.spine.server.storage.given.GivenStorageProject.StgProjectColumns;
import io.spine.test.storage.StgProject;
import io.spine.test.storage.StgProjectId;

/**
 * A storage of the {@link io.spine.test.storage.StgProject} messages.
 *
 * <p>While the message itself is marked as an entity state, this storage operates with it
 * like it is an ordinary message record.
 *
 * <p>This storage defines several {@linkplain StgProjectColumns custom columns} to use in tests.
 *
 * @see DelegatingRecordStorageTest
 * @see StgProjectColumns
 */
public class StgProjectStorage extends RecordStorageUnderTest<StgProjectId, StgProject> {

    public StgProjectStorage(ContextSpec context, StorageFactory factory) {
        super(context, factory.createRecordStorage(context, spec()));
    }

    private static RecordSpec<StgProjectId, StgProject> spec() {
        return new RecordSpec<>(StgProjectId.class, StgProject.class, StgProject::getId,
                                StgProjectColumns.definitions());
    }
}
