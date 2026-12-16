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

package io.spine.server.commandbus

import com.google.common.collect.ImmutableSet
import io.kotest.matchers.string.shouldContain
import io.spine.server.dispatch.DispatchOutcome
import io.spine.server.dispatch.DispatchOutcomes.successfulOutcome
import io.spine.server.type.CommandClass
import io.spine.server.type.CommandEnvelope
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`DelegatingCommandDispatcher` should")
internal class DelegatingCommandDispatcherSpec {

    @Test
    fun `name a nested class of its delegate in its string form`() {
        DelegatingCommandDispatcher.of(NestedDelegate()).toString() shouldContain
                "=io.spine.server.commandbus.DelegatingCommandDispatcherSpec.NestedDelegate"
    }

    private class NestedDelegate : CommandDispatcherDelegate {

        override fun commandClasses(): ImmutableSet<CommandClass> = ImmutableSet.of()

        override fun dispatchCommand(envelope: CommandEnvelope): DispatchOutcome =
            successfulOutcome(envelope)
    }
}
