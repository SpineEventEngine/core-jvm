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

package io.spine.server

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.spine.environment.EnvironmentType
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Checks how the error about an unset value names the type of the environment.
 *
 * Supplements `EnvSettingTest`.
 */
@DisplayName("`EnvSetting` should")
internal class EnvSettingSpec {

    @Test
    fun `name a nested type of the environment which has no value`() {
        val error = shouldThrow<IllegalStateException> {
            EnvSetting<String>().value(Staging::class.java)
        }

        error.message shouldBe
                "Env setting for environment `io.spine.server.EnvSettingSpec.Staging` is unset."
    }

    private class Staging : EnvironmentType<Staging>() {

        override fun enabled(): Boolean = false

        override fun self(): Staging = this
    }
}
