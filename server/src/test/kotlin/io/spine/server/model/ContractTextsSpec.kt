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
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("The texts of contract errors should")
internal class ContractTextsSpec {

    @Test
    fun `tell that an overridden method is not a contract`() {
        contractNotMarked(
            method = "void com.acme.Task.on(TaskDone)",
            contract = "void com.acme.Base.on(TaskDone)"
        ) shouldBe
                "Handler method `void com.acme.Task.on(TaskDone)` overrides" +
                " `void com.acme.Base.on(TaskDone)` which is not marked with `@ContractFor`."
    }

    @Test
    fun `tell which annotation a contract requires`() {
        contractHandlerMismatch(
            method = "void com.acme.Task.on(TaskDone)",
            contract = "void com.acme.Base.on(TaskDone)",
            annotation = "React"
        ) shouldBe
                "Handler method `void com.acme.Task.on(TaskDone)` overrides the contract" +
                " `void com.acme.Base.on(TaskDone)` but is not marked with `@React`."
    }
}
