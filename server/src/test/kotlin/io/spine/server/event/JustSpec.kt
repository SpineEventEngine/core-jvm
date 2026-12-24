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

package io.spine.server.event

import com.google.common.truth.Truth.assertThat
import io.spine.base.Identifier.newUuid
import io.spine.test.event.projectCreated
import io.spine.test.event.projectId
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`Just` should")
internal class JustSpec {

    @Test
    fun `store one value`() {
        val just = Just(validEvent)
        assertThat(just)
            .containsExactly(validEvent)
    }

    @Test
    fun `initialize via static method`() {
        val just = Just.just(validEvent)
        assertThat(just)
            .containsExactly(validEvent)
    }
}

private val validEvent = projectCreated {
    projectId = projectId { id = newUuid() }
}
