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
import io.spine.client.AppQueryResponse
import io.spine.core.ErrorCase
import io.spine.protobuf.AnyPacker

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

        companion object {

            /**
             * Obtains the answer that the application sent to a client.
             *
             * @throws IllegalStateException If the reply has more than one message.
             */
            fun of(reply: AppQueryResponse): Answered {
                val messages = reply.messageList
                check(messages.size <= 1) {
                    "The reply to an Application Query has ${messages.size} messages," +
                            " but a reply has at most one."
                }
                return Answered(messages.singleOrNull()?.let { AnyPacker.unpack(it) })
            }
        }
    }

    /**
     * The application refused the query, or failed to execute it.
     *
     * @property errorCase The kind of the problem.
     */
    class Refused(val errorCase: ErrorCase) : AppQueryResult {

        override fun toString(): String = "refused with `$errorCase`"
    }
}
