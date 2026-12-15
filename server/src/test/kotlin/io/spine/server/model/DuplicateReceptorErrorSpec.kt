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

package io.spine.server.model

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.spine.core.Subscribe
import io.spine.server.event.model.SubscriberSignature
import io.spine.server.model.given.map.DupEventFilterValue
import io.spine.server.model.given.map.DuplicateEventSubscribers
import io.spine.server.model.given.map.DuplicateFilteredRejectionSubscribers
import io.spine.server.model.given.map.DuplicateRejectionCommandSubscribers
import io.spine.server.model.given.map.DuplicateRejectionSubscribers
import io.spine.server.model.given.map.DuplicateStateSubscribers
import io.spine.server.model.given.map.SameNamedEventsWithDuplicateSubscribers
import io.spine.server.model.given.map.TwoEventsWithDuplicateSubscribers
import io.spine.server.projection.model.ProjectionClass.asProjectionClass
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`DuplicateReceptorError` should")
internal class DuplicateReceptorErrorSpec {

    @Test
    fun `list all the unfiltered receptors of an event`() {
        val cls = DuplicateEventSubscribers::class.java
        errorOf(cls) shouldBe duplicateEventReceptors(
            cls.name,
            "Subscribe",
            "ProjectCreated",
            listOf(
                "on(ProjectCreated)",
                "record(ProjectCreated)",
                "update(ProjectCreated, EventContext)"
            )
        )
    }

    @Test
    fun `tell about the duplicates whose methods come first, whatever the order of reflection`() {
        val cls = TwoEventsWithDuplicateSubscribers::class.java
        errorOf(cls) shouldBe duplicateEventReceptors(
            cls.name,
            "Subscribe",
            "ProjectStarted",
            listOf("archive(ProjectStarted)", "notify(ProjectStarted)")
        )
    }

    @Test
    fun `tell apart the duplicates of events with the same simple name`() {
        val cls = SameNamedEventsWithDuplicateSubscribers::class.java
        errorOf(cls) shouldBe duplicateEventReceptors(
            cls.name,
            "Subscribe",
            "ProjectCreated",
            listOf("on(ProjectCreated)", "record(ProjectCreated)")
        )
    }

    @Test
    fun `show the value of each receptor which filters an event by the same value`() {
        val cls = DupEventFilterValue::class.java
        val error = shouldThrow<DuplicateReceptorError> { asProjectionClass(cls) }
        error.message shouldBe duplicateFilterValues(
            cls.name,
            "Subscribe",
            "Int32Imported",
            "value",
            mapOf("onString1(Int32Imported)" to "1", "onStringOne(Int32Imported)" to "+1")
        )
    }

    @Test
    fun `tell about the subscribers to the same entity state`() {
        val cls = DuplicateStateSubscribers::class.java
        errorOf(cls) shouldBe duplicateStateSubscribers(
            cls.name,
            "ModProjectTasks",
            listOf("on(ModProjectTasks)", "refresh(ModProjectTasks, EventContext)")
        )
    }

    @Test
    fun `tell about the receptors of a rejection which do not take the command`() {
        val cls = DuplicateRejectionSubscribers::class.java
        errorOf(cls) shouldBe duplicateRejectionReceptors(
            cls.name,
            "Subscribe",
            "SigCannotCreateProject",
            listOf("log(SigCannotCreateProject, CommandContext)", "on(SigCannotCreateProject)")
        )
    }

    @Test
    fun `show the value of each receptor which filters a rejection by the same value`() {
        val cls = DuplicateFilteredRejectionSubscribers::class.java
        errorOf(cls) shouldBe duplicateFilterValues(
            cls.name,
            "Subscribe",
            "SigCannotCreateProject",
            "project_id.id",
            mapOf(
                "log(SigCannotCreateProject, CommandContext)" to "P1",
                "on(SigCannotCreateProject)" to "P1"
            )
        )
    }

    @Test
    fun `tell about the receptors of a rejection which take the same command`() {
        val cls = DuplicateRejectionCommandSubscribers::class.java
        errorOf(cls) shouldBe duplicateRejectionCommandReceptors(
            cls.name,
            "Subscribe",
            "SigCannotCreateProject",
            "SigCreateProject",
            listOf(
                "log(SigCannotCreateProject, SigCreateProject, CommandContext)",
                "on(SigCannotCreateProject, SigCreateProject)"
            )
        )
    }

    @Test
    fun `require at least two receptors to tell about`() {
        shouldThrow<IllegalArgumentException> {
            duplicateReceptors(
                DuplicateEventSubscribers::class.java, emptyList(), Subscribe::class.java
            )
        }
    }

    private fun errorOf(cls: Class<*>): String? =
        shouldThrow<DuplicateReceptorError> {
            ReceptorMap.create(cls, SubscriberSignature())
        }.message
}
