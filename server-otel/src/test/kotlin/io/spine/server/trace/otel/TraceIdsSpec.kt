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

package io.spine.server.trace.otel

import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.kotest.matchers.string.shouldHaveLength
import io.kotest.matchers.string.shouldMatch
import io.spine.base.Identifier.newUuid
import io.spine.core.SignalId
import io.spine.core.commandId
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Trace ID derivation should")
internal class TraceIdsSpec {

    @Test
    fun `produce a 32-character hex trace ID`() {
        val id = signalId(newUuid())
        traceIdOf(id) shouldHaveLength 32
        traceIdOf(id) shouldMatch HEX
    }

    @Test
    fun `produce a 16-character hex span ID`() {
        val id = signalId(newUuid())
        spanIdOf(id) shouldHaveLength 16
        spanIdOf(id) shouldMatch HEX
    }

    @Test
    fun `be deterministic for the same root signal ID`() {
        val id = signalId(newUuid())
        traceIdOf(id) shouldBe traceIdOf(signalId(id.value()))
        spanIdOf(id) shouldBe spanIdOf(signalId(id.value()))
    }

    @Test
    fun `produce different trace IDs for different root signals`() {
        traceIdOf(signalId(newUuid())) shouldNotBe traceIdOf(signalId(newUuid()))
    }

    @Test
    fun `zero-pad each half of the UUID to 16 hex characters`() {
        val id = signalId("00000000-0000-0001-0000-000000000001")
        traceIdOf(id) shouldBe "00000000000000010000000000000001"
        spanIdOf(id) shouldBe "0000000000000001"
    }

    @Test
    fun `derive a stable trace ID even when the signal ID is not a UUID`() {
        val id = signalId("not-a-uuid")
        traceIdOf(id) shouldHaveLength 32
        traceIdOf(id) shouldMatch HEX
        traceIdOf(id) shouldBe traceIdOf(signalId("not-a-uuid"))
    }

    @Test
    fun `produce valid non-zero IDs for inputs that would otherwise fold to zero`() {
        // `"0".repeat(32)` folds to all-zero bytes; `"ab"` leaves the lower half zero.
        listOf("0".repeat(32), "ab").forEach { value ->
            val id = signalId(value)
            traceIdOf(id) shouldNotBe "0".repeat(32)
            spanIdOf(id) shouldNotBe "0".repeat(16)
        }
    }

    @Test
    fun `guard canonical UUIDs whose halves are zero`() {
        // The nil UUID is all-zero; the second has an all-zero lower half.
        listOf(
            "00000000-0000-0000-0000-000000000000",
            "12345678-1234-1234-0000-000000000000",
        ).forEach { value ->
            val id = signalId(value)
            traceIdOf(id) shouldNotBe "0".repeat(32)
            spanIdOf(id) shouldNotBe "0".repeat(16)
        }
    }

    private fun signalId(value: String): SignalId = commandId { uuid = value }

    private companion object {
        val HEX = Regex("[0-9a-f]+")
    }
}
