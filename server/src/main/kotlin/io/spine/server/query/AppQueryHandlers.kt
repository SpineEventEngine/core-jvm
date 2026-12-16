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

package io.spine.server.query

import io.spine.server.DuplicateAppQueryHandlerException
import io.spine.type.TypeName

/**
 * The handlers of the Application Queries of an application, one for a `Query` type.
 */
internal class AppQueryHandlers private constructor(
    private val byType: Map<TypeName, AppQueryHandler<*, *>>
) {

    /**
     * Finds the handler of the Application Queries with the `Query` messages of the given type.
     *
     * @return The handler, or `null` if the application has none for the type.
     */
    fun find(queryType: TypeName): AppQueryHandler<*, *>? = byType[queryType]

    companion object {

        /**
         * Creates the instance with the given handlers.
         *
         * @throws DuplicateAppQueryHandlerException If two of the handlers execute the queries
         *   of one type.
         */
        fun of(handlers: List<AppQueryHandler<*, *>>): AppQueryHandlers {
            val byType = mutableMapOf<TypeName, AppQueryHandler<*, *>>()
            handlers.forEach { handler ->
                val type = handler.queryType
                val another = byType.put(type, handler)
                if (another != null) {
                    throw DuplicateAppQueryHandlerException(type, listOf(another, handler))
                }
            }
            return AppQueryHandlers(byType)
        }
    }
}
