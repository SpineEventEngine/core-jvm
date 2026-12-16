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

package io.spine.server.storage

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.spine.client.OrderBy
import io.spine.client.orderBy
import io.spine.client.responseFormat
import io.spine.test.client.app.CountActiveUsers
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`QueryConverter` should")
internal class QueryConverterSpec {

    @Test
    fun `name a nested type of the record which has no requested column`() {
        val spec = RecordSpec(String::class.java, CountActiveUsers.Query::class.java) { "" }
        val format = responseFormat {
            orderBy.add(
                orderBy {
                    column = "missing"
                    direction = OrderBy.Direction.ASCENDING
                }
            )
        }

        val error = shouldThrow<IllegalArgumentException> {
            QueryConverter.newQuery(spec, format)
        }

        error.message shouldBe "Cannot find the column `missing` for the type" +
                " `io.spine.test.client.app.CountActiveUsers.Query`."
    }
}
