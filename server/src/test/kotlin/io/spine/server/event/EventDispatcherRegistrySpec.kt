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

import com.google.common.collect.ImmutableSet
import io.kotest.matchers.shouldBe
import io.spine.server.dispatch.DispatchOutcome
import io.spine.server.dispatch.DispatchOutcomes.successfulOutcome
import io.spine.server.entity.model.StateClass
import io.spine.server.given.organizations.Organization
import io.spine.server.type.EventClass
import io.spine.server.type.EventEnvelope
import io.spine.server.type.given.earlierUpdateOf
import io.spine.test.bc.SecretProject
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`EventDispatcherRegistry` should")
internal class EventDispatcherRegistrySpec {

    @Test
    fun `allow the updates of other contexts, whatever the prefix of the type URL`() {
        val filter = EventDispatcherRegistry().attributeFilter()

        filter.test(earlierUpdateOf(Organization::class), OrganizationUpdates) shouldBe true
        filter.test(earlierUpdateOf(SecretProject::class), OrganizationUpdates) shouldBe false
    }
}

/**
 * Takes the updates of [Organization] from any context.
 */
private object OrganizationUpdates : EventDispatcher, StateUpdateDispatcher {

    override fun messageClasses(): ImmutableSet<EventClass> =
        ImmutableSet.of(StateClass.updateEvent())

    override fun stateClasses(): ImmutableSet<StateClass<*>> =
        ImmutableSet.of(StateClass.of(Organization::class.java))

    override fun takesEventsOfOtherContexts(): Boolean = true

    override fun dispatch(envelope: EventEnvelope): DispatchOutcome = successfulOutcome(envelope)
}
