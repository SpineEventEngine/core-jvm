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
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldStartWith
import io.spine.core.Subscribe
import io.spine.model.contexts.projects.rejection.ProjectRejections.SigCannotCreateProject
import io.spine.server.command.model.AssigneeClass.asCommandAssigneeClass
import io.spine.server.event.AbstractEventReactor
import io.spine.server.event.React
import io.spine.server.event.model.EventReactorClass.asReactorClass
import io.spine.server.event.model.EventSubscriberClass.asEventSubscriberClass
import io.spine.server.event.model.SubscriberSignature
import io.spine.server.model.given.receptor.NestedHandlers
import io.spine.server.procman.model.ProcessManagerClass.asProcessManagerClass
import io.spine.server.type.EventEnvelope
import io.spine.server.type.given.GivenEvent
import io.spine.test.procman.event.PmTaskAdded
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Checks that the diagnostics name nested classes as the source code does.
 *
 * The expected names are literals, so that they do not depend on the Java reflection API.
 */
@DisplayName("The diagnostics of the server model should use source names of nested classes")
internal class NestedClassDiagnosticsSpec {

    private val nl = System.lineSeparator()
    private val outer = "io.spine.server.model.given.receptor.NestedHandlers"

    @Nested inner class
    `when telling about a misplaced receptor` {

        @Test
        fun `in the handler class`() {
            val error = shouldThrow<MisplacedReceptorAnnotationError> {
                asProcessManagerClass(NestedHandlers.SubscribingProcess::class.java)
            }

            val process = "$outer.SubscribingProcess"
            error.message shouldStartWith "The process manager class `$process` has a function" +
                    " that cannot be a receptor:" +
                    "\n - The function `$process.on(PmTaskAdded)` is annotated with `@Subscribe`,"
        }

        @Test
        fun `in a companion object`() {
            val error = shouldThrow<MisplacedReceptorAnnotationError> {
                asReactorClass(NestedHandlers.StaticReactor::class.java)
            }

            val reactor = "$outer.StaticReactor"
            val property = "`$reactor.Companion.reaction`"
            error.message shouldStartWith "The event reactor class `$reactor` has functions" +
                    " that cannot be receptors:\n"
            error.message shouldContain
                    receptorAnnotationOnAccessor(
                        property = property,
                        annotation = React::class.java,
                        accessor = PropertyAccessor.GETTER
                    )
            error.message shouldContain "The function `$reactor.on(PmProjectStarted)`" +
                    " is annotated with `@React`, but it is static,"
        }

        @Test
        fun `in a superclass`() {
            val error = shouldThrow<MisplacedReceptorAnnotationError> {
                asReactorClass(NestedHandlers.InheritingReactor::class.java)
            }

            error.message shouldContain "The function `$outer.BaseReactor.on(PmProjectStarted)`" +
                    " is annotated with `@React`, but it is declared in a supertype" +
                    " of `$outer.InheritingReactor`,"
        }

        @Test
        fun `in an abstract superclass`() {
            val error = shouldThrow<MisplacedReceptorAnnotationError> {
                asReactorClass(NestedHandlers.ConcreteReactor::class.java)
            }

            error.message shouldContain
                    "The function `$outer.AbstractReactor.on(PmProjectStarted)`" +
                    " is annotated with `@React`, but it is declared in the abstract class" +
                    " `$outer.AbstractReactor`,"
        }
    }

    @Nested inner class
    `when telling about` {

        @Test
        fun `duplicate receptors`() {
            val error = shouldThrow<DuplicateReceptorError> {
                asEventSubscriberClass(NestedHandlers.DuplicateSubscriber::class.java)
            }

            error.message shouldStartWith "The class `$outer.DuplicateSubscriber` has more than" +
                    " one `@Subscribe` method for the event `PmProjectCreated`:"
        }

        @Test
        fun `clashing filters`() {
            val error = shouldThrow<HandlerFieldFilterClashError> {
                asEventSubscriberClass(NestedHandlers.ClashingSubscriber::class.java)
            }

            val subscriber = "$outer.ClashingSubscriber"
            error.message shouldStartWith "The class `$subscriber` declares the methods"
            error.message shouldContain "`$subscriber.onInt(FieldValuesRecorded)`"
            error.message shouldContain "`$subscriber.onString(FieldValuesRecorded)`"
        }

        @Test
        fun `a filtered command`() {
            val error = shouldThrow<ModelError> {
                asCommandAssigneeClass(NestedHandlers.FilteringAssignee::class.java)
            }

            error.message shouldStartWith "The class `$outer.FilteringAssignee` has" +
                    " an `@Assign` method for the command `PmCreateProject` filtered with `@Where`:"
        }

        @Test
        fun `a filtered entity state`() {
            val error = shouldThrow<ModelError> {
                asEventSubscriberClass(NestedHandlers.FilteringStateSubscriber::class.java)
            }

            error.message shouldStartWith "The class `$outer.FilteringStateSubscriber` has" +
                    " a `@Subscribe` method for the state `ModProjectTasks` filtered with `@Where`:"
        }

        @Test
        fun `a prohibited exception`() {
            val error = shouldThrow<SignatureMismatchException> {
                asEventSubscriberClass(NestedHandlers.ThrowingSubscriber::class.java)
            }

            error.message shouldBe
                    "The method `$outer.ThrowingSubscriber.on(PmProjectCreated)`" +
                    " is declared with an issue:$nl" +
                    " - Error: The method throws `$outer.ImportFailure`." +
                    " Throwing is not allowed for this kind of methods."
        }

        @Test
        fun `a filter by an unknown field`() {
            val method = NestedHandlers.UnknownFieldFilter::class.java
                .getMethod("on", SigCannotCreateProject::class.java)

            val error = shouldThrow<ModelError> { ArgumentFilter.createFilter(method) }

            error.message shouldBe "The message with the type" +
                    " `io.spine.model.contexts.projects.rejection.ProjectRejections" +
                    ".SigCannotCreateProject` does not have the field `missing`."
        }

        @Test
        fun `a method without parameters`() {
            val method = NestedHandlers.NoParameters::class.java.getMethod("on")

            val error = shouldThrow<IllegalArgumentException> {
                ArgumentFilter.createFilter(method)
            }

            error.message shouldBe
                    "The method `$outer.NoParameters.on()` does not have parameters."
        }

        @Test
        fun `a message without a receptor`() {
            val receptors = ReceptorMap.create(
                NestedHandlers.Subscriber::class.java, SubscriberSignature()
            )
            val rejection = EventEnvelope.of(
                GivenEvent.withMessage(SigCannotCreateProject.getDefaultInstance())
            )

            val error = shouldThrow<ModelError> { receptors.receptorFor(rejection) }

            error.message shouldBe "No receptor method found for the type" +
                    " `io.spine.model.contexts.projects.rejection.ProjectRejections" +
                    ".SigCannotCreateProject`."
        }
    }

    @Nested inner class
    `when printing` {

        private val modelClass = asEventSubscriberClass(NestedHandlers.Subscriber::class.java)

        @Test
        fun `a model class`() {
            modelClass.toString() shouldBe "$outer.Subscriber"
        }

        @Test
        fun `a receptor`() {
            val receptors = ReceptorMap.create(
                NestedHandlers.Subscriber::class.java, SubscriberSignature()
            )
            val receptor = receptors.receptorsOf(modelClass.events().single()).single()

            receptor.toString() shouldBe "$outer.Subscriber.on(PmProjectCreated)"
        }
    }

    @Test
    fun `and keep the name of a local class, which has no other full name`() {
        @Suppress(MisplacedReceptorAnnotationError.SUPPRESSION_ID) // Tests check the runtime error.
        class LocalReactor : AbstractEventReactor() {

            @Subscribe
            fun on(@Suppress("UNUSED_PARAMETER") event: PmTaskAdded) = Unit
        }

        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asReactorClass(LocalReactor::class.java)
        }

        val reactor = LocalReactor::class.java.name
        error.message shouldStartWith "The event reactor class `$reactor` has a function" +
                " that cannot be a receptor:\n - The function `$reactor.on(PmTaskAdded)`"
    }
}
