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

package io.spine.server.integration

import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.booleans.shouldBeFalse
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.string.shouldContain
import io.spine.server.BoundedContextBuilder
import io.spine.server.transport.memory.InMemoryTransportFactory
import io.spine.testing.core.given.GivenUserId
import io.spine.testing.server.testApplication
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Checks closing a [ThirdPartyContext], and attaching it to the transport of its application.
 *
 * Supplements `ThirdPartyContextTest`, which checks emitting events, and
 * `ThirdPartyContextSubscriptionSpec`, which checks that client subscriptions do not get them.
 */
@DisplayName("`ThirdPartyContext` should")
internal class ThirdPartyContextSpec {

    @Test
    fun `do nothing when closed before its application is built`() {
        val calendar = ThirdPartyContext.singleTenant("Calendar")

        shouldNotThrowAny {
            calendar.close()
        }
        calendar.isOpen.shouldBeFalse()
    }

    @Test
    fun `close, leaving the contexts of its application open`() {
        val calendar = ThirdPartyContext.singleTenant("Calendar")
        val domain = BoundedContextBuilder.assumingTests()

        testApplication {
            add(domain)
            add(calendar)
        }.use { application ->
            calendar.close()

            calendar.isOpen.shouldBeFalse()
            application.contexts().first().isOpen.shouldBeTrue()
        }
    }

    @Test
    fun `refuse to emit an event once closed`() {
        val calendar = ThirdPartyContext.singleTenant("Calendar")

        testApplication {
            add(BoundedContextBuilder.assumingTests())
            add(calendar)
        }.use {
            calendar.close()

            val error = shouldThrow<IllegalStateException> {
                calendar.emittedEvent(
                    openOfficeDocumentUploaded { id = DocumentId.generate() },
                    GivenUserId.newUuid()
                )
            }
            error.message shouldContain "closed"
        }
    }

    @Test
    fun `refuse to be attached twice`() {
        val calendar = ThirdPartyContext.singleTenant("Calendar")

        InMemoryTransportFactory.newInstance().use { transport ->
            calendar.use {
                calendar.attach(transport)

                val error = shouldThrow<IllegalStateException> {
                    calendar.attach(transport)
                }

                error.message shouldContain "Calendar"
            }
        }
    }
}
