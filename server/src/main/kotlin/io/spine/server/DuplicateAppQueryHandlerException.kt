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

package io.spine.server

import io.spine.server.model.sourceName
import io.spine.server.query.AppQueryHandler
import io.spine.string.Diags
import io.spine.string.joinBackticked
import io.spine.type.TypeName
import java.io.Serial

/**
 * An exception thrown when an [Application] is built with two handlers for
 * the Application Queries of one type.
 *
 * An Application Query has one handler in an application. The `QueryService` of
 * the application finds the handler by the type of the `Query` message, so with two
 * handlers of one type it could not tell which of them answers.
 *
 * @param queryType The type of the `Query` messages.
 * @param handlers The handlers that execute the queries of the type.
 * @see Application.Builder.build
 */
public class DuplicateAppQueryHandlerException internal constructor(
    queryType: TypeName,
    handlers: Collection<AppQueryHandler<*, *>>
) : RuntimeException(messageOf(queryType, handlers)) {

    private companion object {

        @Serial
        private const val serialVersionUID: Long = 0L

        private fun messageOf(
            queryType: TypeName,
            handlers: Collection<AppQueryHandler<*, *>>
        ): String {
            val type = Diags.backtick(queryType)
            val names = handlers.map { it.javaClass.sourceName() }.joinBackticked()
            return "The Application Queries of the type $type cannot be executed by more" +
                    " than one handler: $names." +
                    " Add one handler of this type to the application."
        }
    }
}
