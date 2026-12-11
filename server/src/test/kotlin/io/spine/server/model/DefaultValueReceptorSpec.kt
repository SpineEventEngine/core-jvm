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
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.spine.core.EventContext
import io.spine.server.event.model.EventReactorClass.asReactorClass
import io.spine.server.event.model.EventSubscriberClass.asEventSubscriberClass
import io.spine.server.model.given.receptor.DefaultContextSubscriber
import io.spine.server.model.given.receptor.DefaultValueInheritor
import io.spine.server.model.given.receptor.DefaultValueOwner
import io.spine.server.model.given.receptor.DefaultValuesReactor
import io.spine.server.model.given.receptor.OverloadAmongNamesakes
import io.spine.server.model.given.receptor.OverloadedSubscriber
import io.spine.test.procman.event.PmProjectCreated
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("A receptor with parameters with default values should")
internal class DefaultValueReceptorSpec {

    private val nl = System.lineSeparator()
    private val given = "io.spine.server.model.given.receptor"

    @Test
    fun `be rejected`() {
        val error = shouldThrow<SignatureMismatchException> {
            asEventSubscriberClass(DefaultContextSubscriber::class.java)
        }
        error.message shouldBe
                "The method `$given.DefaultContextSubscriber" +
                ".on(PmProjectCreated, EventContext)`" +
                " is declared with an issue:$nl" +
                " - Error: The function declares the parameter `context` with a default value." +
                " Receptors cannot have parameters with default values."
    }

    @Test
    fun `be rejected naming all such parameters`() {
        val error = shouldThrow<SignatureMismatchException> {
            asReactorClass(DefaultValuesReactor::class.java)
        }
        error.message shouldContain
                " - Error: The function declares the parameters `event`, `context`" +
                " with default values."
    }

    @Test
    fun `be rejected with the overloads generated for it`() {
        val error = shouldThrow<SignatureMismatchException> {
            asEventSubscriberClass(OverloadedSubscriber::class.java)
        }
        error.message shouldContain
                " - Error: The function declares the parameter `context` with a default value."
    }

    @Test
    fun `find the function of an overload generated for it`() {
        val generated = OverloadedSubscriber::class.java
            .getDeclaredMethod("on", PmProjectCreated::class.java)

        generated.parametersWithDefaultValues() shouldContainExactly listOf("context")
    }

    @Test
    fun `find the very function of an overload among its namesakes`() {
        val generated = OverloadAmongNamesakes::class.java
            .getDeclaredMethod("on", PmProjectCreated::class.java)

        generated.parametersWithDefaultValues() shouldContainExactly listOf("context")
    }

    @Test
    fun `not blame an override for the default values it inherits`() {
        val params = arrayOf(PmProjectCreated::class.java, EventContext::class.java)
        val inherited = DefaultValueOwner::class.java.getDeclaredMethod("on", *params)
        val overriding = DefaultValueInheritor::class.java.getDeclaredMethod("on", *params)

        inherited.parametersWithDefaultValues() shouldContainExactly listOf("context")
        overriding.parametersWithDefaultValues().shouldBeEmpty()
    }
}
