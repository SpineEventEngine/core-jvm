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
import io.spine.server.event.model.EventReactorClass.asReactorClass
import io.spine.server.model.given.receptor.GetterNamedReactorProcess
import io.spine.server.model.given.receptor.ReactingGetterProcess
import io.spine.server.model.given.receptor.SeveralReceptorsGetterProcess
import io.spine.server.model.given.receptor.StaticAccessorsProcess
import io.spine.server.model.given.receptor.StaticGetterReactor
import io.spine.server.model.given.receptor.SubscribingSetterProcess
import io.spine.server.model.given.receptor.SubscribingSetterProjection
import io.spine.server.procman.model.ProcessManagerClass.asProcessManagerClass
import io.spine.server.projection.model.ProjectionClass.asProjectionClass
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("The check of receptor placement, for an accessor of a property, should")
internal class AccessorReceptorSpec {

    @Test
    fun `reject a property getter marked as a receptor`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(ReactingGetterProcess::class.java)
        }

        val process = ReactingGetterProcess::class.java.name
        error.message shouldBe "The process manager class `$process` has a function" +
                " that cannot be a receptor:" +
                "\n - ${onAccessor("getter", "$process.reaction", "@React")}"
    }

    @Test
    fun `reject a property setter marked as a receptor, even if its signature matches`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProjectionClass(SubscribingSetterProjection::class.java)
        }

        val projection = SubscribingSetterProjection::class.java.name
        error.message shouldBe "The projection class `$projection` has a function" +
                " that cannot be a receptor:" +
                "\n - ${onAccessor("setter", "$projection.lastEvent", "@Subscribe")}"
    }

    @Test
    fun `report each annotation of an accessor, and not that there are several`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(SeveralReceptorsGetterProcess::class.java)
        }

        val process = SeveralReceptorsGetterProcess::class.java.name
        error.message shouldBe "The process manager class `$process` has a function" +
                " that cannot be a receptor:" +
                "\n - ${onAccessor("getter", "$process.reaction", "@Command")}" +
                "\n - ${onAccessor("getter", "$process.reaction", "@React")}"
    }

    @Test
    fun `report only the accessor, even if the class does not support its annotation`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(SubscribingSetterProcess::class.java)
        }

        val process = SubscribingSetterProcess::class.java.name
        error.message shouldBe "The process manager class `$process` has a function" +
                " that cannot be a receptor:" +
                "\n - ${onAccessor("setter", "$process.lastEvent", "@Subscribe")}"
    }

    @Test
    fun `report static accessors as accessors, naming the property of the companion object`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(StaticAccessorsProcess::class.java)
        }

        val process = StaticAccessorsProcess::class.java.name
        val companion = StaticAccessorsProcess.Companion::class.java.name
        error.message shouldBe "The process manager class `$process` has functions" +
                " that cannot be receptors:" +
                "\n - ${onAccessor("getter", "$companion.reaction", "@React")}" +
                "\n - ${onAccessor("getter", "$companion.reaction", "@Subscribe")}" +
                "\n - ${onAccessor("setter", "$companion.lastEvent", "@React")}"
    }

    @Test
    fun `report a static accessor of an object as an accessor`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asReactorClass(StaticGetterReactor::class.java)
        }

        val reactor = StaticGetterReactor::class.java.name
        error.message shouldBe "The event reactor class `$reactor` has a function" +
                " that cannot be a receptor:" +
                "\n - ${onAccessor("getter", "$reactor.reaction", "@React")}"
    }

    @Test
    fun `report a static function as static, even if it has the name of a getter`() {
        val error = shouldThrow<MisplacedReceptorAnnotationError> {
            asProcessManagerClass(GetterNamedReactorProcess::class.java)
        }

        val process = GetterNamedReactorProcess::class.java.name
        error.message shouldBe "The process manager class `$process` has a function" +
                " that cannot be a receptor:" +
                "\n - The function `$process.getReaction(PmProjectStarted)` is annotated with" +
                " `@React`, but it is static, and only instance functions can be receptors." +
                " Please declare it in the class without `@JvmStatic`."
    }

    /**
     * Describes an accessor of the given property which carries the given annotation.
     */
    private fun onAccessor(accessor: String, property: String, annotation: String): String =
        "The $accessor of the property `$property` is annotated with `$annotation`," +
                " but property accessors cannot be receptors. Please annotate" +
                " a function with `$annotation` instead."
}
