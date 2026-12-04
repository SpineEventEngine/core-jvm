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
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import io.spine.core.Subscribe
import io.spine.server.aggregate.Aggregate
import io.spine.server.command.AbstractAssignee
import io.spine.server.command.AbstractCommander
import io.spine.server.command.Assign
import io.spine.server.command.AsyncAssignee
import io.spine.server.command.AsyncCommander
import io.spine.server.command.Command
import io.spine.server.event.AbstractEventReactor
import io.spine.server.event.AbstractSubscriber
import io.spine.server.event.AsyncEventReactor
import io.spine.server.event.AsyncSubscriber
import io.spine.server.event.EventReactor
import io.spine.server.event.React
import io.spine.server.model.HandlerKind.AGGREGATE
import io.spine.server.model.HandlerKind.COMMANDER
import io.spine.server.model.HandlerKind.COMMAND_ASSIGNEE
import io.spine.server.model.HandlerKind.EVENT_REACTOR
import io.spine.server.model.HandlerKind.EVENT_SUBSCRIBER
import io.spine.server.model.HandlerKind.PROCESS_MANAGER
import io.spine.server.model.HandlerKind.PROJECTION
import io.spine.server.model.given.receptor.ReactingProcess
import io.spine.server.model.given.receptor.ReactingProjection
import io.spine.server.procman.ProcessManager
import io.spine.server.projection.Projection
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`HandlerKind` should")
internal class HandlerKindSpec {

    @Test
    fun `obtain the kind of a base class, and of a class derived from it`() {
        HandlerKind.of(Aggregate::class.java) shouldBe AGGREGATE
        HandlerKind.of(ProcessManager::class.java) shouldBe PROCESS_MANAGER
        HandlerKind.of(ReactingProcess::class.java) shouldBe PROCESS_MANAGER
        HandlerKind.of(Projection::class.java) shouldBe PROJECTION
        HandlerKind.of(ReactingProjection::class.java) shouldBe PROJECTION
        HandlerKind.of(AbstractEventReactor::class.java) shouldBe EVENT_REACTOR
        HandlerKind.of(AsyncEventReactor::class.java) shouldBe EVENT_REACTOR
        HandlerKind.of(AbstractSubscriber::class.java) shouldBe EVENT_SUBSCRIBER
        HandlerKind.of(AsyncSubscriber::class.java) shouldBe EVENT_SUBSCRIBER
        HandlerKind.of(AbstractAssignee::class.java) shouldBe COMMAND_ASSIGNEE
        HandlerKind.of(AsyncAssignee::class.java) shouldBe COMMAND_ASSIGNEE
        HandlerKind.of(AbstractCommander::class.java) shouldBe COMMANDER
        HandlerKind.of(AsyncCommander::class.java) shouldBe COMMANDER
    }

    @Test
    fun `obtain no kind for a class which is not a handler class`() {
        HandlerKind.of(Any::class.java).shouldBeNull()
        HandlerKind.of(String::class.java).shouldBeNull()
        HandlerKind.of(EventReactor::class.java).shouldBeNull()
    }

    @Test
    fun `have base classes which do not derive from one another`() {
        HandlerKind.entries.forEach { kind ->
            HandlerKind.entries.filter { it != kind }.forEach { other ->
                kind.baseClass.isAssignableFrom(other.baseClass).shouldBeFalse()
            }
        }
    }

    @Test
    fun `tell which receptor annotations each kind reads`() {
        AGGREGATE.receptors shouldBe setOf(Assign::class.java, React::class.java)
        PROCESS_MANAGER.receptors shouldBe
                setOf(Assign::class.java, React::class.java, Command::class.java)
        PROJECTION.receptors shouldBe setOf(Subscribe::class.java)
        EVENT_REACTOR.receptors shouldBe setOf(React::class.java)
        EVENT_SUBSCRIBER.receptors shouldBe setOf(Subscribe::class.java)
        COMMAND_ASSIGNEE.receptors shouldBe setOf(Assign::class.java)
        COMMANDER.receptors shouldBe setOf(Command::class.java)

        PROCESS_MANAGER.reads(React::class.java).shouldBeTrue()
        PROCESS_MANAGER.reads(Subscribe::class.java).shouldBeFalse()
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
    fun `describe a receptor which the kind does not read`() {
        PROCESS_MANAGER.unreadReceptor(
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
        EVENT_REACTOR.unreadReceptor(
            method = "`com.acme.TaskReactor.handle(AddTask)`",
            annotation = Assign::class.java,
            noun = "function"
        ) shouldBe
                "The function `com.acme.TaskReactor.handle(AddTask)` is annotated with" +
                " `@Assign`, but event reactors are not command assignees, so the function" +
                " would never be called."
    }

    @Test
    fun `describe a receptor inherited from a superclass`() {
        PROCESS_MANAGER.inheritedReceptor(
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
        PROJECTION.inheritedReceptor(
            method = "`com.acme.BaseView.on(TaskDone)`",
            annotation = Subscribe::class.java,
            handlerClass = "`com.acme.TaskView`",
            noun = "function"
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
            PROCESS_MANAGER.unreadReceptor(
                method = "`com.acme.TaskProcess.on(TaskAdded)`",
                annotation = React::class.java
            )
        }
    }

    @Test
    fun `not describe an annotation which marks no receptor as unread`() {
        shouldThrow<IllegalArgumentException> {
            PROCESS_MANAGER.unreadReceptor(
                method = "`com.acme.TaskProcess.on(TaskAdded)`",
                annotation = Deprecated::class.java
            )
        }
    }

    @Test
    fun `not describe an annotation which the kind does not read as inherited`() {
        shouldThrow<IllegalArgumentException> {
            PROCESS_MANAGER.inheritedReceptor(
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
