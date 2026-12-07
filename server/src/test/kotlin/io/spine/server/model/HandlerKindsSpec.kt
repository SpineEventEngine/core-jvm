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
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.spine.core.Subscribe
import io.spine.server.aggregate.Aggregate
import io.spine.server.command.AbstractAssignee
import io.spine.server.command.AbstractCommander
import io.spine.server.command.Assign
import io.spine.server.command.AsyncCommander
import io.spine.server.command.Command
import io.spine.server.command.Commander
import io.spine.server.entity.model.EntityClass
import io.spine.server.event.AbstractEventReactor
import io.spine.server.event.AbstractSubscriber
import io.spine.server.event.React
import io.spine.server.model.given.receptor.ReactingProcess
import io.spine.server.model.given.receptor.other.PackagePrivateReactors
import io.spine.server.procman.ProcessManager
import io.spine.server.projection.Projection
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`HandlerKinds` should")
internal class HandlerKindsSpec {

    private val baseClasses = listOf(
        Aggregate::class.java,
        ProcessManager::class.java,
        Projection::class.java,
        AbstractEventReactor::class.java,
        AbstractSubscriber::class.java,
        AbstractAssignee::class.java,
        AbstractCommander::class.java
    )

    @Test
    fun `name the kinds after their base classes`() {
        baseClasses.map { kindName(it) } shouldBe listOf(
            "aggregate",
            "process manager",
            "projection",
            "event reactor",
            "subscriber",
            "assignee",
            "commander"
        )
    }

    @Test
    fun `tell which receptor annotations each kind reads`() {
        baseClasses.associate { cls ->
            kindName(cls) to cls.declaredReceptors().toSet()
        } shouldBe mapOf(
            "aggregate" to setOf(Assign::class.java, React::class.java),
            "process manager" to setOf(Assign::class.java, React::class.java, Command::class.java),
            "projection" to setOf(Subscribe::class.java),
            "event reactor" to setOf(React::class.java),
            "subscriber" to setOf(Subscribe::class.java),
            "assignee" to setOf(Assign::class.java),
            "commander" to setOf(Command::class.java)
        )

        ProcessManager::class.java.reads(React::class.java).shouldBeTrue()
        ProcessManager::class.java.reads(Subscribe::class.java).shouldBeFalse()
    }

    @Test
    fun `have base classes which do not derive from one another`() {
        baseClasses.forEach { cls ->
            baseClasses.filter { it != cls }.forEach { other ->
                cls.isAssignableFrom(other).shouldBeFalse()
            }
        }
    }

    @Test
    fun `read only the receptor annotations`() {
        baseClasses.forEach { cls ->
            Receptors.all shouldContainAll cls.declaredReceptors()
        }
    }

    @Test
    fun `list all the receptor annotations`() {
        Receptors.all shouldBe setOf(
            Assign::class.java,
            Command::class.java,
            React::class.java,
            Subscribe::class.java
        )
    }

    @Test
    fun `find the base class of a handler class`() {
        ReactingProcess::class.java.kindBaseClass() shouldBe ProcessManager::class.java
        AsyncCommander::class.java.kindBaseClass() shouldBe AbstractCommander::class.java
        ProcessManager::class.java.kindBaseClass() shouldBe ProcessManager::class.java
    }

    @Test
    fun `find no base class for a class which is not a handler class`() {
        EntityClass::class.java.kindBaseClass().shouldBeNull()
        Commander::class.java.kindBaseClass().shouldBeNull()
    }

    @Test
    fun `not name the kind of a class which inherits the receptors`() {
        val error = shouldThrow<IllegalArgumentException> {
            kindName(ReactingProcess::class.java)
        }

        error.message shouldContain ReactingProcess::class.java.name
    }

    @Test
    fun `call methods functions in Kotlin code`() {
        Receptors.KOTLIN_NOUN shouldBe "function"
        Receptors.JAVA_NOUN shouldBe "method"
        ReactingProcess::class.java.methodNoun() shouldBe Receptors.KOTLIN_NOUN
        PackagePrivateReactors::class.java.methodNoun() shouldBe Receptors.JAVA_NOUN
    }

    @Test
    fun `describe a receptor which the kind does not read`() {
        unreadReceptor(
            baseClass = ProcessManager::class.java,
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
        unreadReceptor(
            baseClass = AbstractEventReactor::class.java,
            method = "`com.acme.TaskReactor.handle(AddTask)`",
            annotation = Assign::class.java,
            noun = Receptors.KOTLIN_NOUN
        ) shouldBe
                "The function `com.acme.TaskReactor.handle(AddTask)` is annotated with" +
                " `@Assign`, but event reactors are not command assignees, so the function" +
                " would never be called."
    }

    @Test
    fun `hint at the receptor which generates commands on events in a commander`() {
        unreadReceptor(
            baseClass = AbstractCommander::class.java,
            method = "`com.acme.TaskCommander.on(TaskAdded)`",
            annotation = React::class.java
        ) shouldBe
                "The method `com.acme.TaskCommander.on(TaskAdded)` is annotated with" +
                " `@React`, but commanders do not react to events, so the method" +
                " would never be called. Please use `@Command` to handle events in" +
                " a commander."
    }

    @Test
    fun `hint at the receptor of a subscriber`() {
        unreadReceptor(
            baseClass = AbstractSubscriber::class.java,
            method = "`com.acme.TaskSubscriber.on(TaskAdded)`",
            annotation = React::class.java
        ) shouldBe
                "The method `com.acme.TaskSubscriber.on(TaskAdded)` is annotated with" +
                " `@React`, but subscribers do not react to events, so the method" +
                " would never be called. Please use `@Subscribe` to handle events in" +
                " a subscriber."
    }

    @Test
    fun `describe a receptor inherited from a superclass`() {
        inheritedReceptor(
            baseClass = ProcessManager::class.java,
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
        inheritedReceptor(
            baseClass = Projection::class.java,
            method = "`com.acme.BaseView.on(TaskDone)`",
            annotation = Subscribe::class.java,
            handlerClass = "`com.acme.TaskView`",
            noun = Receptors.KOTLIN_NOUN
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
            unreadReceptor(
                baseClass = ProcessManager::class.java,
                method = "`com.acme.TaskProcess.on(TaskAdded)`",
                annotation = React::class.java
            )
        }
    }

    @Test
    fun `not describe an annotation which marks no receptor as unread`() {
        shouldThrow<IllegalArgumentException> {
            unreadReceptor(
                baseClass = ProcessManager::class.java,
                method = "`com.acme.TaskProcess.on(TaskAdded)`",
                annotation = Deprecated::class.java
            )
        }
    }

    @Test
    fun `not describe an annotation which the kind does not read as inherited`() {
        shouldThrow<IllegalArgumentException> {
            inheritedReceptor(
                baseClass = ProcessManager::class.java,
                method = "`com.acme.BaseProcess.on(TaskDone)`",
                annotation = Subscribe::class.java,
                handlerClass = "`com.acme.TaskProcess`"
            )
        }
    }

    @Test
    fun `not describe a receptor for a class which declares no receptors`() {
        shouldThrow<IllegalArgumentException> {
            unreadReceptor(
                baseClass = ReactingProcess::class.java,
                method = "`com.acme.TaskProcess.on(TaskAdded)`",
                annotation = Subscribe::class.java
            )
        }
    }

    @Test
    fun `provide the ID of the compile-time suppression`() {
        Receptors.SUPPRESSION_ID shouldBe "MisplacedReceptor"
    }
}

/**
 * Obtains the receptor annotations which this base class declares.
 */
private fun Class<*>.declaredReceptors(): List<Class<out Annotation>> =
    getDeclaredAnnotation(Receptors::class.java).value.map { it.java }
