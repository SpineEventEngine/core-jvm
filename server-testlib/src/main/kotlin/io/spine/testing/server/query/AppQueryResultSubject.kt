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

package io.spine.testing.server.query

import com.google.common.truth.FailureMetadata
import com.google.common.truth.Subject
import com.google.common.truth.Truth.assertAbout
import com.google.common.truth.extensions.proto.ProtoSubject
import com.google.common.truth.extensions.proto.ProtoTruth.protos
import com.google.protobuf.Empty
import io.spine.annotation.VisibleForTesting
import io.spine.core.ErrorCase
import io.spine.testing.server.query.AppQueryResult.Answered
import io.spine.testing.server.query.AppQueryResult.Refused

/**
 * A set of assertions for the result of an Application Query.
 *
 * The application answers a query in one of three ways, and the subject has a method
 * for each:
 *
 *  - with the response of the handler: [hasResponseThat];
 *  - with no response, because a [read-side filter][io.spine.server.stand.ReadSideFilter]
 *    removed it: [hasNoResponse];
 *  - with an error: [isRefusedWith].
 *
 * @see io.spine.testing.server.blackbox.AppBlackBox.assertAppQuery
 */
@VisibleForTesting
public class AppQueryResultSubject private constructor(
    metadata: FailureMetadata,
    private val result: AppQueryResult?
) : Subject(metadata, result) {

    /**
     * Verifies that the application answered with a response, and obtains the subject
     * for checking the response.
     */
    public fun hasResponseThat(): ProtoSubject {
        val response = (result as? Answered)?.response
        if (response == null) {
            failWithActual("expected", "a response")
            return ignoreCheck().about(protos()).that(Empty.getDefaultInstance())
        }
        return check("response()").about(protos()).that(response)
    }

    /**
     * Verifies that the application executed the query, and a read-side filter removed
     * the response.
     */
    public fun hasNoResponse() {
        if (result !is Answered || result.response != null) {
            failWithActual("expected", "an answer with no response")
        }
    }

    /**
     * Verifies that the application refused the query, or failed to execute it, with
     * the given error case.
     */
    public fun isRefusedWith(errorCase: ErrorCase) {
        if (result !is Refused || result.errorCase != errorCase) {
            failWithActual("expected to be refused with", errorCase)
        }
    }

    internal companion object {

        /**
         * Creates the subject for the given result.
         */
        fun assertResult(result: AppQueryResult): AppQueryResultSubject =
            assertAbout(::AppQueryResultSubject).that(result)
    }
}
