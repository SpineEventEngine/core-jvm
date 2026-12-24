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

package io.spine.testing.server.query;

import io.spine.client.EntityStateWithVersion;
import io.spine.client.QueryResponse;
import io.spine.core.Response;
import io.spine.core.Version;
import io.spine.testing.server.blackbox.BbTask;
import io.spine.testing.server.blackbox.BbTaskId;

import static io.spine.base.Identifier.newUuid;
import static io.spine.base.Time.currentTime;
import static io.spine.protobuf.AnyPacker.pack;
import static io.spine.testing.server.query.GivenResponseStatus.ok;

final class QueryResultSubjectTestEnv {

    private static final String TASK_1_TITLE = "Clean dishes";
    private static final String TASK_1_DESCRIPTION = "Do clean all the dishes";

    private static final String TASK_2_TITLE = "Do the laundry";
    private static final String TASK_2_DESCRIPTION = "Do the laundry very efficiently";

    /** Prevents instantiation of this test env class. */
    private QueryResultSubjectTestEnv() {
    }

    static QueryResponse responseWithSingleEntity() {
        var stateWithVersion = EntityStateWithVersion.newBuilder()
                .setState(pack(state1()))
                .setVersion(version1())
                .build();
        var queryResponse = QueryResponse.newBuilder()
                .setResponse(responseOk())
                .addMessage(stateWithVersion)
                .build();
        return queryResponse;
    }

    static QueryResponse responseWithMultipleEntities() {
        var stateWithVersion1 = EntityStateWithVersion.newBuilder()
                .setState(pack(state1()))
                .setVersion(version1())
                .build();
        var stateWithVersion2 = EntityStateWithVersion.newBuilder()
                .setState(pack(state2()))
                .setVersion(version2())
                .build();
        var queryResponse = QueryResponse.newBuilder()
                .setResponse(responseOk())
                .addMessage(stateWithVersion1)
                .addMessage(stateWithVersion2)
                .build();
        return queryResponse;
    }

    private static BbTask state1() {
        var id = BbTaskId.newBuilder()
                .setUuid(newUuid())
                .build();
        var state = BbTask.newBuilder()
                .setTaskId(id)
                .setTitle(TASK_1_TITLE)
                .setDescription(TASK_1_DESCRIPTION)
                .build();
        return state;
    }

    static BbTask state2() {
        var id = BbTaskId.newBuilder()
                .setUuid(newUuid())
                .build();
        var state = BbTask.newBuilder()
                .setTaskId(id)
                .setTitle(TASK_2_TITLE)
                .setDescription(TASK_2_DESCRIPTION)
                .build();
        return state;
    }

    private static Version version1() {
        return Version.newBuilder()
                .setNumber(15)
                .setTimestamp(currentTime())
                .build();
    }

    static Version version2() {
        return Version.newBuilder()
                .setNumber(42)
                .setTimestamp(currentTime())
                .build();
    }

    private static Response responseOk() {
        return Response.newBuilder()
                .setStatus(ok())
                .build();
    }
}
