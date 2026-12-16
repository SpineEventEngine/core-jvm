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

import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`Class.sourceName()` should name")
internal class ClassExtsSpec {

    private val spec = "io.spine.server.model.ClassExtsSpec"

    private class Outer {

        class Nested

        companion object
    }

    @Suppress("ClassName") // Tests a name with a dollar sign.
    class `With$Dollar`

    @Test
    fun `a top-level class`() {
        ClassExtsSpec::class.java.sourceName() shouldBe spec
    }

    @Test
    fun `a nested class, at any depth`() {
        Outer::class.java.sourceName() shouldBe "$spec.Outer"
        Outer.Nested::class.java.sourceName() shouldBe "$spec.Outer.Nested"
        Map.Entry::class.java.sourceName() shouldBe "java.util.Map.Entry"
    }

    @Test
    fun `a companion object`() {
        Outer.Companion::class.java.sourceName() shouldBe "$spec.Outer.Companion"
    }

    @Test
    fun `a class which has a dollar sign in its own name`() {
        `With$Dollar`::class.java.sourceName() shouldBe "$spec.With\$Dollar"
    }

    @Test
    fun `a local class, giving its binary name`() {
        class Local

        assertBinaryName(Local::class.java)
    }

    @Test
    fun `a class nested in a local one, giving its binary name`() {
        class Local {
            inner class Inner
        }

        assertBinaryName(Local.Inner::class.java)
    }

    @Test
    fun `an anonymous class, giving its binary name`() {
        val anonymous = object : Any() {}

        assertBinaryName(anonymous.javaClass)
    }

    private fun assertBinaryName(cls: Class<*>) {
        cls.canonicalName.shouldBeNull()
        cls.sourceName() shouldBe cls.name
    }
}
