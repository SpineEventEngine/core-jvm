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

package io.spine.server.integration

import io.kotest.matchers.shouldBe
import io.spine.server.entity.model.StateClass
import io.spine.server.given.organizations.Organization
import io.spine.server.type.given.earlierUpdateOf
import io.spine.test.bc.SecretProject
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`StateUpdatePublisher` should")
internal class StateUpdatePublisherSpec {

    @Test
    fun `pass on the updates of its state, whatever the prefix of the type URL`() {
        val publisher =
            StateUpdatePublisher(IntegrationBroker(), StateClass.of(Organization::class.java))

        publisher.canDispatch(earlierUpdateOf(Organization::class)) shouldBe true
        publisher.canDispatch(earlierUpdateOf(SecretProject::class)) shouldBe false
    }
}
