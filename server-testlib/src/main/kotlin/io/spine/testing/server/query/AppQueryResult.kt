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

import com.google.protobuf.Message
import io.spine.core.ErrorCase
import java.lang.System.lineSeparator

/**
 * Tells how an application under test answered an Application Query.
 */
internal sealed interface AppQueryResult {

    /**
     * The application executed the query.
     *
     * @property response The response, or `null` if a read-side filter removed it.
     */
    class Answered(val response: Message?) : AppQueryResult {

        override fun toString(): String =
            if (response == null) "answered with no response" else "answered with: $response"
    }

    /**
     * The application refused the query, or failed to execute it.
     *
     * @property errorCase The kind of the problem.
     * @property records What the application wrote to its log while it served the query.
     */
    class Refused(val errorCase: ErrorCase, val records: List<String>) : AppQueryResult {

        override fun toString(): String =
            (listOf("refused with `$errorCase`") + records).joinToString(lineSeparator())
    }
}
