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

import com.google.common.testing.NullPointerTester
import io.kotest.matchers.shouldBe
import io.spine.core.Versions.checkIsIncrement
import io.spine.core.Versions.increment
import io.spine.testing.UtilityClassTest
import io.spine.testing.core.given.GivenVersion.withNumber
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@DisplayName("`Versions` utility should")
internal class VersionsTest : UtilityClassTest<Versions>(Versions::class.java) {

    override fun configure(tester: NullPointerTester) {
        super.configure(tester)
        tester.setDefault(Version::class.java, Version.getDefaultInstance())
    }

    @Test
    fun `check 'Version' increment`() {
        assertThrows<IllegalArgumentException> {
            checkIsIncrement(
                withNumber(2),
                withNumber(1)
            )
        }
    }

    @Test
    fun `increment 'Version'`() {
        val v1 = withNumber(1)
        increment(v1).number shouldBe v1.number + 1
    }
}
