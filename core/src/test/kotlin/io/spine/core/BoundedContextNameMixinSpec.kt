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

import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldEndWith
import io.spine.core.BoundedContextNames.newName
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("`BoundedContextNameMixin` should")
internal class BoundedContextNameMixinSpec {

    @Test
    fun `return the value of the name`() {
        val name = newName("Ordering")
        name.value() shouldBe "Ordering"
    }

    @Nested
    inner class `convert to a system context name` {

        @Test
        fun `appending '_System' suffix`() {
            val name = newName("Inventory")
            name.toSystem().value() shouldEndWith "_System"
        }

        @Test
        fun `deriving from the domain context name`() {
            val name = newName("Inventory")
            name.toSystem().value() shouldBe "Inventory_System"
        }
    }

    @Nested
    inner class `check if a name is the system context of another` {

        @Test
        fun `returning true for the system counterpart`() {
            val domain = newName("Sales")
            val system = domain.toSystem()
            system.isSystemOf(domain) shouldBe true
        }

        @Test
        fun `returning false for an unrelated name`() {
            val sales = newName("Sales")
            val shipment = newName("Shipment")
            sales.isSystemOf(shipment) shouldBe false
        }

        @Test
        fun `returning false for the domain name itself`() {
            val domain = newName("Billing")
            domain.isSystemOf(domain) shouldBe false
        }
    }
}
