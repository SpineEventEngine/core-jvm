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

import io.spine.core.ErrorCase
import io.spine.type.TypeName
import java.io.Serial

/**
 * An exception thrown when a read of an [AppQueryHandler] is refused, or fails.
 *
 * The [errorCase] is the one that a client gets when it sends the same query to
 * the [QueryService][io.spine.server.QueryService]. For example, it is `UNSUPPORTED_REQUEST`
 * for a state type that no Bounded Context serves, and `TENANT_ERROR` for a tenant that
 * does not fit the context.
 *
 * A handler may catch the exception, and answer without the states that it could not read.
 * If the handler does not catch it, the Application Query is answered with the same
 * error case.
 *
 * @property errorCase The kind of the problem with the read.
 * @param stateType The type of the entity states that the handler asked for.
 * @see AppQueryContext.run
 */
public class RefusedReadException internal constructor(
    public val errorCase: ErrorCase,
    stateType: TypeName
) : RuntimeException(
    "The read of entity states of the type `$stateType` was refused with `$errorCase`."
) {

    private companion object {

        @Serial
        private const val serialVersionUID: Long = 0L
    }
}
