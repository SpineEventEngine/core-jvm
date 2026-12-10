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
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.spine.server.event.model.EventReactorClass.asReactorClass
import io.spine.server.event.model.EventSubscriberClass.asEventSubscriberClass
import io.spine.server.model.given.receptor.GenericClassSubscriber
import io.spine.server.model.given.receptor.GenericSubscriber
import io.spine.server.model.given.receptor.GenericSubscriberWithWrongParameter
import io.spine.server.model.given.receptor.TwoTypeParametersReactor
import io.spine.server.type.EventClass
import io.spine.test.procman.event.PmProjectCreated
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("A receptor with type parameters should")
internal class GenericReceptorSpec {

    private val nl = System.lineSeparator()
    private val given = "io.spine.server.model.given.receptor"

    @Test
    fun `be rejected`() {
        val error = shouldThrow<SignatureMismatchException> {
            asEventSubscriberClass(GenericSubscriber::class.java)
        }
        error.message shouldBe
                "The method `$given.GenericSubscriber.on(PmProjectCreated)`" +
                " is declared with an issue:$nl" +
                " - Error: The method declares the type parameter `E`." +
                " Receptors cannot have type parameters."
    }

    @Test
    fun `be rejected naming all its type parameters`() {
        val error = shouldThrow<SignatureMismatchException> {
            asReactorClass(TwoTypeParametersReactor::class.java)
        }
        error.message shouldBe
                "The method `$given.TwoTypeParametersReactor" +
                ".on(PmProjectCreated, EventContext)`" +
                " is declared with an issue:$nl" +
                " - Error: The method declares type parameters `E`, `C`." +
                " Receptors cannot have type parameters."
    }

    @Test
    fun `be reported before other errors`() {
        val error = shouldThrow<SignatureMismatchException> {
            asEventSubscriberClass(GenericSubscriberWithWrongParameter::class.java)
        }
        error.message shouldBe
                "The method `$given.GenericSubscriberWithWrongParameter" +
                ".on(PmProjectCreated, String)`" +
                " is declared with issues:$nl" +
                " - Error: The method declares the type parameter `E`." +
                " Receptors cannot have type parameters.$nl" +
                " - Error: Invalid parameter types." +
                " Please refer to the documentation of `@Subscribe`" +
                " for allowed types of parameters."
    }

    @Test
    fun `not be confused with a receptor of a generic class`() {
        asEventSubscriberClass(GenericClassSubscriber::class.java).events() shouldContainExactly
                setOf(EventClass.from(PmProjectCreated::class.java))
    }
}
