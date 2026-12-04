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
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldContainAll
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.spine.core.Subscribe
import io.spine.server.aggregate.Aggregate
import io.spine.server.aggregate.model.AggregateClass
import io.spine.server.command.AbstractAssignee
import io.spine.server.command.AbstractCommander
import io.spine.server.command.Assign
import io.spine.server.command.Command
import io.spine.server.command.model.CommanderClass
import io.spine.server.entity.model.EntityClass
import io.spine.server.event.AbstractEventReactor
import io.spine.server.event.AbstractSubscriber
import io.spine.server.event.React
import io.spine.server.event.model.EventReactorClass
import io.spine.server.model.given.receptor.ReactingProcess
import io.spine.server.model.given.receptor.other.PackagePrivateReactors
import io.spine.server.procman.ProcessManager
import io.spine.server.procman.model.ProcessManagerClass
import io.spine.server.projection.Projection
import io.spine.server.projection.model.ProjectionClass
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`HandlerKind` should")
internal class HandlerKindSpec {

    private val processManager = ProcessManagerClass::class.java.handlerKind()
    private val projection = ProjectionClass::class.java.handlerKind()
    private val eventReactor = EventReactorClass::class.java.handlerKind()

    @Test
    fun `list the kinds which the model classes of handler classes declare`() {
        HandlerKind.all.map { it.name to it.baseClass } shouldBe listOf(
            "aggregate" to Aggregate::class,
            "process manager" to ProcessManager::class,
            "projection" to Projection::class,
            "event reactor" to AbstractEventReactor::class,
            "event subscriber" to AbstractSubscriber::class,
            "command assignee" to AbstractAssignee::class,
            "commander" to AbstractCommander::class
        )
    }

    @Test
    fun `have base classes which do not derive from one another`() {
        HandlerKind.all.forEach { kind ->
            HandlerKind.all.filter { it != kind }.forEach { other ->
                kind.baseClass.java.isAssignableFrom(other.baseClass.java).shouldBeFalse()
            }
        }
    }

    @Test
    fun `tell which receptor annotations each kind reads`() {
        HandlerKind.all.associate { kind ->
            kind.name to kind.receptors.map { it.java }.toSet()
        } shouldBe mapOf(
            "aggregate" to setOf(Assign::class.java, React::class.java),
            "process manager" to setOf(Assign::class.java, React::class.java, Command::class.java),
            "projection" to setOf(Subscribe::class.java),
            "event reactor" to setOf(React::class.java),
            "event subscriber" to setOf(Subscribe::class.java),
            "command assignee" to setOf(Assign::class.java),
            "commander" to setOf(Command::class.java)
        )

        processManager.reads(React::class.java).shouldBeTrue()
        processManager.reads(Subscribe::class.java).shouldBeFalse()
    }

    @Test
    fun `read only the receptor annotations`() {
        HandlerKind.all.forEach { kind ->
            HandlerKind.receptorAnnotations shouldContainAll kind.receptors.map { it.java }
        }
    }

    @Test
    fun `list all the receptor annotations`() {
        HandlerKind.receptorAnnotations shouldBe setOf(
            Assign::class.java,
            Command::class.java,
            React::class.java,
            Subscribe::class.java
        )
    }

    @Test
    fun `be inherited by the subclasses of a model class`() {
        CustomAggregateClass::class.java.handlerKind().name shouldBe "aggregate"
    }

    @Test
    fun `not be obtained from a model class which does not declare it`() {
        val error = shouldThrow<IllegalStateException> {
            EntityClass::class.java.handlerKind()
        }

        error.message shouldContain EntityClass::class.java.name
    }

    @Test
    fun `call methods functions in Kotlin code`() {
        HandlerKind.KOTLIN_NOUN shouldBe "function"
        HandlerKind.JAVA_NOUN shouldBe "method"
        ReactingProcess::class.java.methodNoun() shouldBe HandlerKind.KOTLIN_NOUN
        PackagePrivateReactors::class.java.methodNoun() shouldBe HandlerKind.JAVA_NOUN
    }

    @Test
    fun `describe a receptor which the kind does not read`() {
        processManager.unreadReceptor(
            method = "`com.acme.TaskProcess.on(TaskAdded)`",
            annotation = Subscribe::class.java
        ) shouldBe
                "The method `com.acme.TaskProcess.on(TaskAdded)` is annotated with" +
                " `@Subscribe`, but process managers do not subscribe to events, so the method" +
                " would never be called. Please use `@React` to handle events in" +
                " a process manager."
    }

    @Test
    fun `describe a receptor of a Kotlin function which the kind does not read`() {
        eventReactor.unreadReceptor(
            method = "`com.acme.TaskReactor.handle(AddTask)`",
            annotation = Assign::class.java,
            noun = HandlerKind.KOTLIN_NOUN
        ) shouldBe
                "The function `com.acme.TaskReactor.handle(AddTask)` is annotated with" +
                " `@Assign`, but event reactors are not command assignees, so the function" +
                " would never be called."
    }

    @Test
    fun `hint at the receptor which generates commands on events in a commander`() {
        CommanderClass::class.java.handlerKind().unreadReceptor(
            method = "`com.acme.TaskCommander.on(TaskAdded)`",
            annotation = React::class.java
        ) shouldBe
                "The method `com.acme.TaskCommander.on(TaskAdded)` is annotated with" +
                " `@React`, but commanders do not react to events, so the method" +
                " would never be called. Please use `@Command` to handle events in" +
                " a commander."
    }

    @Test
    fun `describe a receptor inherited from a superclass`() {
        processManager.inheritedReceptor(
            method = "`com.acme.BaseProcess.on(TaskDone)`",
            annotation = React::class.java,
            handlerClass = "`com.acme.TaskProcess`"
        ) shouldBe
                "The method `com.acme.BaseProcess.on(TaskDone)` is annotated with `@React`," +
                " but it is declared in a supertype of `com.acme.TaskProcess`, and only" +
                " the receptors declared in the class itself are called. Override the method" +
                " in `com.acme.TaskProcess`, or move it there if it cannot be overridden," +
                " and annotate it with `@React`."
    }

    @Test
    fun `describe a receptor of a Kotlin function inherited from a superclass`() {
        projection.inheritedReceptor(
            method = "`com.acme.BaseView.on(TaskDone)`",
            annotation = Subscribe::class.java,
            handlerClass = "`com.acme.TaskView`",
            noun = HandlerKind.KOTLIN_NOUN
        ) shouldBe
                "The function `com.acme.BaseView.on(TaskDone)` is annotated with" +
                " `@Subscribe`, but it is declared in a supertype of `com.acme.TaskView`," +
                " and only the receptors declared in the class itself are called. Override" +
                " the function in `com.acme.TaskView`, or move it there if it cannot be" +
                " overridden, and annotate it with `@Subscribe`."
    }

    @Test
    fun `not describe an annotation which the kind reads as unread`() {
        shouldThrow<IllegalArgumentException> {
            processManager.unreadReceptor(
                method = "`com.acme.TaskProcess.on(TaskAdded)`",
                annotation = React::class.java
            )
        }
    }

    @Test
    fun `not describe an annotation which marks no receptor as unread`() {
        shouldThrow<IllegalArgumentException> {
            processManager.unreadReceptor(
                method = "`com.acme.TaskProcess.on(TaskAdded)`",
                annotation = Deprecated::class.java
            )
        }
    }

    @Test
    fun `not describe an annotation which the kind does not read as inherited`() {
        shouldThrow<IllegalArgumentException> {
            processManager.inheritedReceptor(
                method = "`com.acme.BaseProcess.on(TaskDone)`",
                annotation = Subscribe::class.java,
                handlerClass = "`com.acme.TaskProcess`"
            )
        }
    }

    @Test
    fun `provide the ID of the compile-time suppression`() {
        HandlerKind.SUPPRESSION_ID shouldBe "MisplacedReceptor"
    }
}

/**
 * A model class which inherits the kind of [AggregateClass].
 */
private abstract class CustomAggregateClass(cls: Class<Aggregate<*, *, *>>) :
    AggregateClass<Aggregate<*, *, *>>(cls)
