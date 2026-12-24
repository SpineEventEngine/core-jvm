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

package io.spine.core

import com.google.protobuf.Timestamp
import com.google.protobuf.util.Timestamps
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Tests `WithTime` via `Version`, which implements the interface through `VersionMixin`.
 */
@DisplayName("`WithTime` should")
internal class WithTimeSpec {

    private fun versionAt(epochSeconds: Long): Version =
        Versions.newVersion(1, Timestamps.fromSeconds(epochSeconds))

    @Nested
    inner class `check 'isAfter'` {

        @Test
        fun `returning true when timestamp is after the reference`() {
            val v = versionAt(200)
            v.isAfter(ts(100)) shouldBe true
        }

        @Test
        fun `returning false when timestamp equals the reference`() {
            val v = versionAt(100)
            v.isAfter(ts(100)) shouldBe false
        }

        @Test
        fun `returning false when timestamp is before the reference`() {
            val v = versionAt(50)
            v.isAfter(ts(100)) shouldBe false
        }
    }

    @Nested
    inner class `check 'isBefore'` {

        @Test
        fun `returning true when timestamp is before the reference`() {
            val v = versionAt(50)
            v.isBefore(ts(100)) shouldBe true
        }

        @Test
        fun `returning false when timestamp equals the reference`() {
            val v = versionAt(100)
            v.isBefore(ts(100)) shouldBe false
        }

        @Test
        fun `returning false when timestamp is after the reference`() {
            val v = versionAt(200)
            v.isBefore(ts(100)) shouldBe false
        }
    }

    @Nested
    inner class `check 'isBetween'` {

        @Test
        fun `returning true when timestamp is strictly within the period`() {
            val v = versionAt(150)
            v.isBetween(ts(100), ts(200)) shouldBe true
        }

        @Test
        fun `returning true when timestamp equals the end bound (inclusive)`() {
            val v = versionAt(200)
            v.isBetween(ts(100), ts(200)) shouldBe true
        }

        @Test
        fun `returning false when timestamp equals the start bound (exclusive)`() {
            val v = versionAt(100)
            v.isBetween(ts(100), ts(200)) shouldBe false
        }

        @Test
        fun `returning false when timestamp is before the period`() {
            val v = versionAt(50)
            v.isBetween(ts(100), ts(200)) shouldBe false
        }
    }

    @Test
    fun `convert to 'Instant'`() {
        val v = versionAt(1_000_000)
        val instant = v.instant()
        instant shouldNotBe null
        instant.epochSecond shouldBe 1_000_000
    }

    private fun ts(epochSeconds: Long): Timestamp = Timestamps.fromSeconds(epochSeconds)
}
