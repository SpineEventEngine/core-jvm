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

import io.kotest.matchers.shouldBe
import io.spine.base.Field
import io.spine.server.model.ArgumentFilter.acceptingType
import io.spine.server.model.ArgumentFilter.createFilter
import io.spine.server.model.given.filter.FieldValueFilters
import io.spine.server.model.given.filter.FieldValuesRecorded
import io.spine.server.model.given.filter.FieldValuesRecordedKt.nested
import io.spine.server.model.given.filter.Legume.BEAN
import io.spine.server.model.given.filter.Legume.PEA
import io.spine.server.model.given.filter.fieldValuesRecorded
import io.spine.type.TypeName
import java.lang.reflect.Method
import kotlin.reflect.KFunction
import kotlin.reflect.jvm.javaMethod
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Checks how [ArgumentFilter] parses the `@Where` value for fields of different types.
 *
 * Supplements [ArgumentFilterTest].
 */
@DisplayName("`ArgumentFilter` should")
internal class ArgumentFilterSpec {

    @Test
    fun `accept the given type, written as a name or as a URL with any prefix`() {
        val field = Field.parse("string_value").path()
        val filter = acceptingType(field, TypeName.of("spine.test.Task"))

        fun accepts(type: String) = filter.test(fieldValuesRecorded { stringValue = type })

        accepts("spine.test.Task") shouldBe true
        accepts("p/spine.test.Task") shouldBe true
        accepts("type.spine.io/spine.test.Task") shouldBe true
        accepts("spine.test.AnotherTask") shouldBe false
        accepts("p/spine.test.AnotherTask") shouldBe false
        accepts("p/another.spine.test.Task") shouldBe false
        accepts("") shouldBe false
    }

    @Nested inner class
    `parse the expected value of` {

        private val nestedFive = nested { int32Value = 5 }
        private val nestedSix = nested { int32Value = 6 }

        @Test
        fun `an 'int32' field`() {
            assertFilter(
                receptor = FieldValueFilters::onInt32,
                expected = 42,
                accepted = fieldValuesRecorded { int32Value = 42 },
                rejected = fieldValuesRecorded { int32Value = 43 }
            )
        }

        @Test
        fun `an 'int64' field`() {
            assertFilter(
                receptor = FieldValueFilters::onInt64,
                expected = 4_200_000_000L,
                accepted = fieldValuesRecorded { int64Value = 4_200_000_000L },
                rejected = fieldValuesRecorded { int64Value = 42L }
            )
        }

        @Test
        fun `a 'uint32' field`() {
            assertFilter(
                receptor = FieldValueFilters::onUInt32,
                expected = 7,
                accepted = fieldValuesRecorded { uint32Value = 7 },
                rejected = fieldValuesRecorded { uint32Value = 8 }
            )
        }

        @Test
        fun `a 'bool' field`() {
            assertFilter(
                receptor = FieldValueFilters::onBool,
                expected = true,
                accepted = fieldValuesRecorded { boolValue = true },
                rejected = fieldValuesRecorded { boolValue = false }
            )
        }

        @Test
        fun `a 'float' field`() {
            assertFilter(
                receptor = FieldValueFilters::onFloat,
                expected = 0.5f,
                accepted = fieldValuesRecorded { floatValue = 0.5f },
                rejected = fieldValuesRecorded { floatValue = 0.25f }
            )
        }

        @Test
        fun `a 'double' field`() {
            assertFilter(
                receptor = FieldValueFilters::onDouble,
                expected = 0.25,
                accepted = fieldValuesRecorded { doubleValue = 0.25 },
                rejected = fieldValuesRecorded { doubleValue = 0.5 }
            )
        }

        @Test
        fun `a 'string' field`() {
            assertFilter(
                receptor = FieldValueFilters::onString,
                expected = "foo",
                accepted = fieldValuesRecorded { stringValue = "foo" },
                rejected = fieldValuesRecorded { stringValue = "bar" }
            )
        }

        @Test
        fun `an enum field`() {
            assertFilter(
                receptor = FieldValueFilters::onEnum,
                expected = PEA,
                accepted = fieldValuesRecorded { legume = PEA },
                rejected = fieldValuesRecorded { legume = BEAN }
            )
        }

        @Test
        fun `a message field`() {
            assertFilter(
                receptor = FieldValueFilters::onMessage,
                expected = nestedFive,
                accepted = fieldValuesRecorded { nested = nestedFive },
                rejected = fieldValuesRecorded { nested = nestedSix }
            )
        }

        @Test
        fun `an 'int32' field of a nested message`() {
            assertFilter(
                receptor = FieldValueFilters::onNestedInt32,
                expected = 5,
                accepted = fieldValuesRecorded { nested = nestedFive },
                rejected = fieldValuesRecorded { nested = nestedSix }
            )
        }
    }
}

private fun assertFilter(
    receptor: KFunction<*>,
    expected: Any,
    accepted: FieldValuesRecorded,
    rejected: FieldValuesRecorded
) {
    val filter = createFilter(methodOf(receptor))
    filter.expectedValue() shouldBe expected
    filter.test(accepted) shouldBe true
    filter.test(rejected) shouldBe false
}

private fun methodOf(receptor: KFunction<*>): Method =
    requireNotNull(receptor.javaMethod) { "`$receptor` is not backed by a JVM method." }
