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

package io.spine.server.event.model

import io.kotest.matchers.shouldBe
import io.spine.core.Subscribe
import io.spine.server.given.organizations.Organization
import io.spine.server.type.given.earlierUpdateOf
import io.spine.test.bc.SecretProject
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`StateSubscriberMethod` should")
internal class StateSubscriberMethodSpec {

    @Test
    fun `take the updates of its state, whatever the prefix of the type URL`() {
        val method = OrganizationWatch::class.java
            .getDeclaredMethod("on", Organization::class.java)
        val filter = StateSubscriberMethod(method, StateSubscriberSpec.MESSAGE).filter()

        filter.test(earlierUpdateOf(Organization::class).message()) shouldBe true
        filter.test(earlierUpdateOf(SecretProject::class).message()) shouldBe false
    }
}

/**
 * Declares a receptor of the updates of an entity state.
 */
private class OrganizationWatch {

    @Subscribe
    @Suppress("UNUSED_PARAMETER", "unused") // Only the signature is used.
    fun on(state: Organization) {
        // Do nothing.
    }
}
