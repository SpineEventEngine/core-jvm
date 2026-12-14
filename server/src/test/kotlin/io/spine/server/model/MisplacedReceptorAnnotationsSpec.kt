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
import io.spine.server.command.Command
import io.spine.server.event.AbstractEventReactor
import io.spine.server.event.AbstractSubscriber
import io.spine.server.event.React
import io.spine.server.model.given.receptor.ReactingProcess
import io.spine.server.procman.ProcessManager
import io.spine.server.projection.Projection
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`MisplacedReceptorAnnotations` should")
internal class MisplacedReceptorAnnotationsSpec {

    @Test
    fun `describe a method with two receptor annotations`() {
        severalReceptorAnnotations(
            method = "`com.acme.TaskProcess.on(TaskAdded)`",
            annotations = listOf(Subscribe::class.java, React::class.java)
        ) shouldBe
                "The method `com.acme.TaskProcess.on(TaskAdded)` is annotated with `@React`" +
                " and `@Subscribe`, but a method can have only one receptor annotation." +
                " Please keep the annotation that matches what the method accepts and returns."
    }

    @Test
    fun `describe a Kotlin function with more than two receptor annotations`() {
        severalReceptorAnnotations(
            method = "`com.acme.TaskProcess.on(TaskAdded)`",
            annotations = listOf(Subscribe::class.java, React::class.java, Command::class.java),
            noun = MethodNoun.KOTLIN
        ) shouldBe
                "The function `com.acme.TaskProcess.on(TaskAdded)` is annotated with" +
                " `@Command`, `@React`, and `@Subscribe`, but a function can have only one" +
                " receptor annotation. Please keep the annotation that matches what" +
                " the function accepts and returns."
    }

    @Test
    fun `not describe a single annotation as several ones`() {
        shouldThrow<IllegalArgumentException> {
            severalReceptorAnnotations(
                method = "`com.acme.TaskProcess.on(TaskAdded)`",
                annotations = listOf(React::class.java, React::class.java)
            )
        }
    }

    @Test
    fun `not describe several annotations if one of them marks no receptor`() {
        shouldThrow<IllegalArgumentException> {
            severalReceptorAnnotations(
                method = "`com.acme.TaskProcess.on(TaskAdded)`",
                annotations = listOf(React::class.java, Subscribe::class.java,
                    Deprecated::class.java)
            )
        }
    }

    @Test
    fun `describe a receptor which the base class does not support`() {
        unsupportedReceptorAnnotation(
            baseClass = ProcessManager::class.java,
            method = "`com.acme.TaskProcess.on(TaskAdded)`",
            annotation = Subscribe::class.java
        ) shouldBe
                "The method `com.acme.TaskProcess.on(TaskAdded)` is annotated with" +
                " `@Subscribe`, but process managers do not subscribe to events." +
                " Please use `@React` to handle events in a process manager."
    }

    @Test
    fun `describe a receptor of a Kotlin function which the base class does not support`() {
        unsupportedReceptorAnnotation(
            baseClass = AbstractEventReactor::class.java,
            method = "`com.acme.TaskReactor.handle(AddTask)`",
            annotation = Assign::class.java,
            noun = MethodNoun.KOTLIN
        ) shouldBe
                "The function `com.acme.TaskReactor.handle(AddTask)` is annotated with" +
                " `@Assign`, but event reactors are not command assignees."
    }

    @Test
    fun `hint at the receptor which generates commands on events in a commander`() {
        unsupportedReceptorAnnotation(
            baseClass = AbstractCommander::class.java,
            method = "`com.acme.TaskCommander.on(TaskAdded)`",
            annotation = React::class.java
        ) shouldBe
                "The method `com.acme.TaskCommander.on(TaskAdded)` is annotated with" +
                " `@React`, but commanders do not react to events." +
                " Please use `@Command` to handle events in a commander."
    }

    @Test
    fun `hint at the receptor of a subscriber`() {
        unsupportedReceptorAnnotation(
            baseClass = AbstractSubscriber::class.java,
            method = "`com.acme.TaskSubscriber.on(TaskAdded)`",
            annotation = React::class.java
        ) shouldBe
                "The method `com.acme.TaskSubscriber.on(TaskAdded)` is annotated with" +
                " `@React`, but subscribers do not react to events." +
                " Please use `@Subscribe` to handle events in a subscriber."
    }

    @Test
    fun `describe a receptor inherited from a superclass`() {
        inheritedReceptorAnnotation(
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
        inheritedReceptorAnnotation(
            baseClass = Projection::class.java,
            method = "`com.acme.BaseView.on(TaskDone)`",
            annotation = Subscribe::class.java,
            handlerClass = "`com.acme.TaskView`",
            noun = MethodNoun.KOTLIN
        ) shouldBe
                "The function `com.acme.BaseView.on(TaskDone)` is annotated with" +
                " `@Subscribe`, but it is declared in a supertype of `com.acme.TaskView`," +
                " and only the receptors declared in the class itself are called. Override" +
                " the function in `com.acme.TaskView`, or move it there if it cannot be" +
                " overridden, and annotate it with `@Subscribe`."
    }

    @Test
    fun `describe a receptor of a Kotlin abstract class`() {
        receptorAnnotationInAbstractType(
            method = "`com.acme.BaseProcess.on(TaskDone)`",
            annotation = React::class.java,
            supertype = "`com.acme.BaseProcess`",
            kind = AbstractTypeKind.ABSTRACT_CLASS,
            noun = MethodNoun.KOTLIN
        ) shouldBe
                "The function `com.acme.BaseProcess.on(TaskDone)` is annotated with `@React`," +
                " but it is declared in the abstract class `com.acme.BaseProcess`, and only" +
                " the receptors declared in a concrete handler class are called. Please move" +
                " the receptor to the concrete class, or, if the subclasses override" +
                " the function, mark it with `@ContractFor(handler = React::class)` instead of" +
                " `@React` and annotate the overrides with `@React`."
    }

    @Test
    fun `describe a receptor of a Java interface`() {
        receptorAnnotationInAbstractType(
            method = "`com.acme.Assigning.handle(AddTask)`",
            annotation = Assign::class.java,
            supertype = "`com.acme.Assigning`",
            kind = AbstractTypeKind.INTERFACE
        ) shouldBe
                "The method `com.acme.Assigning.handle(AddTask)` is annotated with `@Assign`," +
                " but it is declared in the interface `com.acme.Assigning`, and only" +
                " the receptors declared in a concrete handler class are called. Please move" +
                " the receptor to the concrete class, or, if the subclasses override" +
                " the method, mark it with `@ContractFor(handler = Assign.class)` instead of" +
                " `@Assign` and annotate the overrides with `@Assign`."
    }

    @Test
    fun `not describe an annotation of an abstract type which marks no receptor`() {
        shouldThrow<IllegalArgumentException> {
            receptorAnnotationInAbstractType(
                method = "`com.acme.BaseProcess.on(TaskDone)`",
                annotation = DisplayName::class.java,
                supertype = "`com.acme.BaseProcess`",
                kind = AbstractTypeKind.ABSTRACT_CLASS
            )
        }
    }

    @Test
    fun `describe a static receptor of a Java class`() {
        receptorAnnotationOnStatic(
            method = "`com.acme.TaskProcess.on(TaskAdded)`",
            annotation = React::class.java
        ) shouldBe
                "The method `com.acme.TaskProcess.on(TaskAdded)` is annotated with `@React`," +
                " but it is static, and only instance methods can be receptors." +
                " Please remove the `static` modifier."
    }

    @Test
    fun `describe a static receptor of a companion object`() {
        receptorAnnotationOnStatic(
            method = "`com.acme.TaskProcess.on(TaskAdded)`",
            annotation = React::class.java,
            noun = MethodNoun.KOTLIN
        ) shouldBe
                "The function `com.acme.TaskProcess.on(TaskAdded)` is annotated with" +
                " `@React`, but it is static, and only instance functions can be receptors." +
                " Please declare it in the class without `@JvmStatic`."
    }

    @Test
    fun `describe a property accessor marked as a receptor`() {
        receptorAnnotationOnAccessor(
            property = "`com.acme.TaskProcess.lastStatus`",
            annotation = React::class.java,
            accessor = PropertyAccessor.SETTER
        ) shouldBe
                "The setter of the property `com.acme.TaskProcess.lastStatus` is annotated" +
                " with `@React`, but property accessors cannot be receptors. Please annotate" +
                " a function with `@React` instead."
    }

    @Test
    fun `not describe a static method whose annotation marks no receptor`() {
        shouldThrow<IllegalArgumentException> {
            receptorAnnotationOnStatic(
                method = "`com.acme.TaskProcess.on(TaskAdded)`",
                annotation = Deprecated::class.java
            )
        }
    }

    @Test
    fun `not describe an accessor whose annotation marks no receptor`() {
        shouldThrow<IllegalArgumentException> {
            receptorAnnotationOnAccessor(
                property = "`com.acme.TaskProcess.lastStatus`",
                annotation = Deprecated::class.java,
                accessor = PropertyAccessor.GETTER
            )
        }
    }

    @Test
    fun `not describe an annotation which the base class supports`() {
        shouldThrow<IllegalArgumentException> {
            unsupportedReceptorAnnotation(
                baseClass = ProcessManager::class.java,
                method = "`com.acme.TaskProcess.on(TaskAdded)`",
                annotation = React::class.java
            )
        }
    }

    @Test
    fun `not describe an annotation which marks no receptor`() {
        shouldThrow<IllegalArgumentException> {
            unsupportedReceptorAnnotation(
                baseClass = ProcessManager::class.java,
                method = "`com.acme.TaskProcess.on(TaskAdded)`",
                annotation = Deprecated::class.java
            )
        }
    }

    @Test
    fun `not describe an annotation which the base class does not support as inherited`() {
        shouldThrow<IllegalArgumentException> {
            inheritedReceptorAnnotation(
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
            unsupportedReceptorAnnotation(
                baseClass = ReactingProcess::class.java,
                method = "`com.acme.TaskProcess.on(TaskAdded)`",
                annotation = Subscribe::class.java
            )
        }
    }

    @Test
    fun `provide the ID of the compile-time suppression`() {
        MisplacedReceptorAnnotationError.SUPPRESSION_ID shouldBe "MisplacedReceptorAnnotation"
    }
}
