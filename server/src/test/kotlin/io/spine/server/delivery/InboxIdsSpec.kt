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

package io.spine.server.delivery

import io.kotest.matchers.shouldBe
import io.spine.test.delivery.Calc
import io.spine.type.TypeName
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Supplements [InboxIdsTest] with the cases of the type of the target.
 */
@DisplayName("`InboxIds` should")
internal class InboxIdsSpec {

    @Test
    fun `address an inbox by the name of the entity state type, not by its URL`() {
        val inboxId = InboxIds.wrap("some-calc", TypeName.of(Calc::class.java))

        inboxId.typeName shouldBe Calc.getDescriptor().fullName
    }

    @Test
    fun `keep the type of the target in the field where earlier versions stored its URL`() {
        val field = InboxId.getDescriptor().findFieldByNumber(2)

        field.name shouldBe "type_name"
    }
}
