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

package io.spine.server.procman.model

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.spine.server.BoundedContextBuilder
import io.spine.server.application
import io.spine.server.procman.model.ProcessManagerClass.asProcessManagerClass
import io.spine.server.procman.model.given.InheritingProcess
import io.spine.server.procman.model.given.ReactingProcess
import io.spine.server.procman.model.given.SubscribersOnlyProcess
import io.spine.server.procman.model.given.SubscribingBaseProcess
import io.spine.server.procman.model.given.SubscribingProcess
import io.spine.server.procman.model.given.SubscribingProcessRepository
import io.spine.server.serverEnvironment
import io.spine.server.singleTenantContext
import io.spine.server.type.EventClass
import io.spine.test.procman.event.PmProjectCreated
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("The check of `@Subscribe` methods in process managers should")
internal class SubscriberInProcessManagerSpec {

    @Test
    fun `reject a '@Subscribe' method, naming the class and the method`() {
        val error = shouldThrow<SubscriberInProcessManagerError> {
            asProcessManagerClass(SubscribingProcess::class.java)
        }

        val process = SubscribingProcess::class.java.name
        error.message shouldBe "The process manager class `$process` declares a method" +
                " annotated with `@Subscribe`: `$process.on(PmTaskAdded)`." +
                " A process manager never calls such methods." +
                " Use `@React` to handle events in a process manager."
    }

    @Test
    fun `name every '@Subscribe' method, whatever its visibility`() {
        val error = shouldThrow<SubscriberInProcessManagerError> {
            asProcessManagerClass(SubscribersOnlyProcess::class.java)
        }

        val process = SubscribersOnlyProcess::class.java.name
        error.message shouldContain "declares methods annotated with `@Subscribe`:" +
                " `$process.on(PmProjectCreated)`, `$process.on(PmTaskAdded)`."
    }

    @Test
    fun `reject a '@Subscribe' method inherited from a superclass`() {
        val error = shouldThrow<SubscriberInProcessManagerError> {
            asProcessManagerClass(InheritingProcess::class.java)
        }

        val process = InheritingProcess::class.java.name
        val superclass = SubscribingBaseProcess::class.java.name
        error.message shouldContain "The process manager class `$process` declares a method" +
                " annotated with `@Subscribe`: `$superclass.on(PmProjectStarted)`."
    }

    @Test
    fun `reject a process manager class added to a context`() {
        shouldThrow<SubscriberInProcessManagerError> {
            applicationOf(singleTenantContext("Subscribing") {
                add(SubscribingProcess::class.java)
            })
        }
    }

    @Test
    fun `reject the repository of such process managers when the context is built`() {
        shouldThrow<SubscriberInProcessManagerError> {
            applicationOf(singleTenantContext("SubscribingRepository") {
                add(SubscribingProcessRepository())
            })
        }
    }

    @Test
    fun `accept a process manager which reacts on events`() {
        val processClass = asProcessManagerClass(ReactingProcess::class.java)

        processClass.reactsOnEvent(EventClass.from(PmProjectCreated::class.java)).shouldBeTrue()
        applicationOf(singleTenantContext("Reacting") {
            add(ReactingProcess::class.java)
        })
    }

    /**
     * Builds an application of the given context and closes it at once.
     */
    private fun applicationOf(context: BoundedContextBuilder) =
        application {
            serverEnvironment = serverEnvironment {}
            add(context)
        }.close()
}
