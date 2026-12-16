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

package io.spine.server.event.model

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.string.shouldEndWith
import io.spine.model.contexts.projects.rejection.ProjectRejections.SigCannotCreateProject
import io.spine.server.type.EventClass
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Checks the diagnostics of [RejectionDispatchKeys].
 *
 * Supplements [RejectionDispatchKeysTest].
 */
@DisplayName("`RejectionDispatchKeys` should")
internal class RejectionDispatchKeysSpec {

    private class NotCommand

    @Suppress("UNUSED_PARAMETER", "unused") // The method is only inspected, never called.
    private class Receptors {

        fun on(rejection: SigCannotCreateProject, second: NotCommand) = Unit
    }

    @Test
    fun `name the class of the second parameter as the source code does`() {
        val method = Receptors::class.java.getMethod(
            "on", SigCannotCreateProject::class.java, NotCommand::class.java
        )

        val error = shouldThrow<IllegalArgumentException> {
            RejectionDispatchKeys.of(EventClass.from(SigCannotCreateProject::class.java), method)
        }

        error.message shouldEndWith
                "but has `io.spine.server.event.model.RejectionDispatchKeysSpec.NotCommand`."
    }
}
