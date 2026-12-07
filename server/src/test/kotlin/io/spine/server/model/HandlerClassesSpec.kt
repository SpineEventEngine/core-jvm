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

@DisplayName("`HandlerClasses` should")
internal class HandlerClassesSpec {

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
    fun `name handler classes after their base classes`() {
        baseClasses.map { handlerClassNoun(it) } shouldBe listOf(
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
    fun `tell which receptor annotations each base class lists`() {
        baseClasses.associate { cls ->
            handlerClassNoun(cls) to cls.declaredReceptors().toSet()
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
        ReactingProcess::class.java.handlerBaseClass() shouldBe ProcessManager::class.java
        AsyncCommander::class.java.handlerBaseClass() shouldBe AbstractCommander::class.java
        ProcessManager::class.java.handlerBaseClass() shouldBe ProcessManager::class.java
    }

    @Test
    fun `find no base class for a class which is not a handler class`() {
        EntityClass::class.java.handlerBaseClass().shouldBeNull()
        Commander::class.java.handlerBaseClass().shouldBeNull()
    }

    @Test
    fun `give no noun for a class which only inherits the receptors`() {
        val error = shouldThrow<IllegalArgumentException> {
            handlerClassNoun(ReactingProcess::class.java)
        }

        error.message shouldContain ReactingProcess::class.java.name
    }

    @Test
    fun `call methods functions in Kotlin code`() {
        MisplacedReceptorError.KOTLIN_NOUN shouldBe "function"
        MisplacedReceptorError.JAVA_NOUN shouldBe "method"
        ReactingProcess::class.java.methodNoun() shouldBe MisplacedReceptorError.KOTLIN_NOUN
        PackagePrivateReactors::class.java.methodNoun() shouldBe MisplacedReceptorError.JAVA_NOUN
    }
}

/**
 * Obtains the receptor annotations which this base class declares.
 */
private fun Class<*>.declaredReceptors(): List<Class<out Annotation>> =
    getDeclaredAnnotation(Receptors::class.java).value.map { it.java }
