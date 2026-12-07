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
import io.spine.server.command.AbstractCommander
import io.spine.server.command.Assign
import io.spine.server.event.AbstractEventReactor
import io.spine.server.event.AbstractSubscriber
import io.spine.server.event.React
import io.spine.server.model.given.receptor.ReactingProcess
import io.spine.server.procman.ProcessManager
import io.spine.server.projection.Projection
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`MisplacedReceptors` should")
internal class MisplacedReceptorsSpec {

    @Test
    fun `describe a receptor which the base class does not list`() {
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
    fun `describe a receptor of a Kotlin function which the base class does not list`() {
        unreadReceptor(
            baseClass = AbstractEventReactor::class.java,
            method = "`com.acme.TaskReactor.handle(AddTask)`",
            annotation = Assign::class.java,
            noun = MisplacedReceptorError.KOTLIN_NOUN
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
            noun = MisplacedReceptorError.KOTLIN_NOUN
        ) shouldBe
                "The function `com.acme.BaseView.on(TaskDone)` is annotated with" +
                " `@Subscribe`, but it is declared in a supertype of `com.acme.TaskView`," +
                " and only the receptors declared in the class itself are called. Override" +
                " the function in `com.acme.TaskView`, or move it there if it cannot be" +
                " overridden, and annotate it with `@Subscribe`."
    }

    @Test
    fun `not describe an annotation which the base class lists as unread`() {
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
    fun `not describe an annotation which the base class does not list as inherited`() {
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
        MisplacedReceptorError.SUPPRESSION_ID shouldBe "MisplacedReceptor"
    }
}
