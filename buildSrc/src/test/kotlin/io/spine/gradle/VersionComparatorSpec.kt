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

package io.spine.gradle

import io.kotest.matchers.ints.shouldBeGreaterThan
import io.kotest.matchers.ints.shouldBeLessThan
import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`VersionComparator` should")
internal class VersionComparatorSpec {

    /**
     * Asserts that [newer] compares above [older], checking both directions.
     */
    private fun assertNewer(newer: String, older: String) {
        VersionComparator.compare(newer, older) shouldBeGreaterThan 0
        VersionComparator.compare(older, newer) shouldBeLessThan 0
    }

    @Test
    fun `compare numeric segments as numbers`() {
        assertNewer("10.0.0", "9.2.0")
        assertNewer("2.10.0", "2.9.1")
        assertNewer("1.0.10", "1.0.9")
    }

    @Test
    fun `compare numeric qualifier segments as numbers`() {
        assertNewer("2.0.0-SNAPSHOT.100", "2.0.0-SNAPSHOT.99")
        assertNewer("2.0.0-SNAPSHOT.100", "2.0.0-SNAPSHOT.070")
    }

    @Test
    fun `compare the number of a milestone or a release candidate as a number`() {
        assertNewer("2.0.0-M10", "2.0.0-M9")
        assertNewer("2.0.0-RC10", "2.0.0-RC9")
    }

    @Test
    fun `compare any number within a qualifier segment as a number`() {
        assertNewer("2.0.0-jdk11", "2.0.0-jdk8")
        assertNewer("1.0.0-beta10", "1.0.0-beta2")
        assertNewer("8.0-rc-2", "8.0-rc-1")
    }

    @Test
    fun `ignore the separator between a qualifier and its number`() {
        assertNewer("2.0.0-M10", "2.0.0-M.9")
        assertNewer("2.0.0-RC10", "2.0.0-RC.9")
        assertNewer("1.0.0-beta10", "1.0.0-beta.2")
        VersionComparator.compare("2.0.0-M.9", "2.0.0-M9") shouldBe 0
        VersionComparator.compare("2.0.0-M-9", "2.0.0-M9") shouldBe 0
    }

    @Test
    fun `rank a release candidate above a milestone`() {
        assertNewer("2.0.0-RC1", "2.0.0-M1")
        assertNewer("2.0.0-RC1", "2.0.0-M10")
        assertNewer("2.0.0-RC.1", "2.0.0-M.2")
        assertNewer("2.0.0-rc1", "2.0.0-M2")
    }

    @Test
    fun `treat a release as newer than its pre-release`() {
        assertNewer("2.0.0", "2.0.0-SNAPSHOT.100")
        assertNewer("1.0.0", "1.0.0-RC.2")
        assertNewer("2.0.0", "2.0.0-RC10")
    }

    @Test
    fun `order the snapshots of a pre-release between the previous one and itself`() {
        val ascending = listOf(
            "2.0.0-M1",
            "2.0.0-M2-SNAPSHOT.001",
            "2.0.0-M2-SNAPSHOT.002",
            "2.0.0-M2-SNAPSHOT.010",
            "2.0.0-M2",
            "2.0.0-M10-SNAPSHOT.001",
            "2.0.0-M10",
            "2.0.0-RC1-SNAPSHOT.001",
            "2.0.0-RC1",
            "2.0.0",
        )
        ascending.forEachIndexed { index, older ->
            ascending.drop(index + 1).forEach { newer -> assertNewer(newer, older) }
        }
    }

    @Test
    fun `ignore the separator and the case in a snapshot of a pre-release`() {
        VersionComparator.compare("2.0.0-M2-SNAPSHOT-001", "2.0.0-M2-SNAPSHOT.001") shouldBe 0
        assertNewer("2.0.0-M2", "2.0.0-M2-SNAPSHOT-001")
        assertNewer("2.0.0-M2", "2.0.0-M2-snapshot.001")
        assertNewer("2.0.0-M2", "2.0.0-M2SNAPSHOT.001")
    }

    @Test
    fun `order a snapshot of a pre-release below any other version derived from it`() {
        assertNewer("2.0.0-M2-alpha", "2.0.0-M2-SNAPSHOT.001")
        assertNewer("2.0.0-M2-alpha", "2.0.0-M2")
        assertNewer("2.0.0-M2.1", "2.0.0-M2-SNAPSHOT.001")
    }

    @Test
    fun `treat a longer version as newer when the common segments are equal`() {
        assertNewer("1.0.1", "1.0")
        assertNewer("1.0.0-RC.1", "1.0.0-RC")
    }

    @Test
    fun `ignore the case of textual segments`() {
        assertNewer("1.0.0-snapshot.10", "1.0.0-SNAPSHOT.2")
        VersionComparator.compare("1.0.0-RC", "1.0.0-rc") shouldBe 0
    }

    @Test
    fun `order a numeric segment before a textual one`() {
        assertNewer("1.0.0-alpha", "1.0.0-1")
    }

    @Test
    fun `treat equal versions as equal`() {
        VersionComparator.compare("2.0.0-SNAPSHOT.070", "2.0.0-SNAPSHOT.070") shouldBe 0
        VersionComparator.compare("31.1-jre", "31.1-jre") shouldBe 0
    }

    @Test
    fun `treat numbers differing only in leading zeros as equal`() {
        VersionComparator.compare("2.0.0-M09", "2.0.0-M9") shouldBe 0
        VersionComparator.compare("2.0.0-RC09", "2.0.0-RC9") shouldBe 0
        VersionComparator.compare("2.0.0-SNAPSHOT.070", "2.0.0-SNAPSHOT.70") shouldBe 0
    }
}
