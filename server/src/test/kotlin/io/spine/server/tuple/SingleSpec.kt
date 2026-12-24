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

package io.spine.server.tuple

import com.google.common.testing.EqualsTester
import com.google.common.testing.NullPointerTester
import com.google.protobuf.Empty
import com.google.protobuf.Message
import io.spine.testing.TestValues
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertEquals
import com.google.common.truth.Truth.assertThat
import com.google.common.testing.SerializableTester.reserializeAndAssert
import com.google.protobuf.StringValue
import org.junit.jupiter.api.DisplayName

@DisplayName("`Single` should")
class SingleSpec {

    @Test
    fun `not accept nulls`() {
        NullPointerTester()
            .setDefault(Message::class.java, TestValues.newUuidValue())
            .testAllPublicStaticMethods(Single::class.java)
    }

    @Test
    fun `support equality`() {
        val v1 = TestValues.newUuidValue()
        val v2 = TestValues.newUuidValue()

        val s1 = Single.of(v1)
        val s1a = Single.of(v1)
        val s2 = Single.of(v2)

        EqualsTester()
            .addEqualityGroup(s1, s1a)
            .addEqualityGroup(s2)
            .testEquals()
    }

    @Test
    fun `prohibit default value for A`() {
        assertThrows(IllegalArgumentException::class.java) {
            Single.of(StringValue.getDefaultInstance())
        }
    }

    @Test
    fun `prohibit 'Empty' A`() {
        assertThrows(IllegalArgumentException::class.java) {
            Single.of(Empty.getDefaultInstance())
        }
    }

    @Test
    fun `return value and report presence`() {
        val a = TestValues.newUuidValue()
        val single = Single.of(a)

        assertEquals(a, single.a)
        assertThat(single.hasA()).isTrue()
    }

    @Test
    fun `be iterable and return the only element`() {
        val a = TestValues.newUuidValue()
        val single = Single.of(a)

        val it = single.iterator()
        assertThat(it.hasNext()).isTrue()
        assertEquals(a, it.next())
        assertThat(it.hasNext()).isFalse()
    }

    @Test
    fun `be serializable`() {
        val a = TestValues.newUuidValue()
        reserializeAndAssert(Single.of(a))
    }
}
