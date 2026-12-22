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

import com.google.common.truth.Truth.assertThat
import io.kotest.matchers.shouldBe
import io.spine.core.Subscribe
import io.spine.server.event.AbstractSubscriber
import io.spine.server.event.model.SubscriberSignature
import io.spine.server.given.model.signature.CoinTossed
import io.spine.server.model.MatchCriterion.ACCESS_MODIFIER
import java.lang.reflect.Method
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Method signature in Kotlin should")
class KotlinMethodSignatureSpec {

    @Test
    fun `be accepted with the 'internal' access modifier`() {
        val method = subscriberIn(TfEventSubscriber::class.java)
        assertMatches(method)
    }

    @Test
    fun `be accepted if a declaring class is 'internal'`() {
        val method = subscriberIn(TfInternalSubscriber::class.java)
        assertMatches(method)
    }

    @Test
    fun `be accepted if a declaring class is 'private'`() {
        val method = subscriberIn(TfPrivateSubscriber::class.java)
        assertMatches(method)
    }

    @Test
    fun `warn on private subscribing receptor`() {
        val method = subscriberIn(TfInternalWithPrivate::class.java)
        val mismatch = ACCESS_MODIFIER.test(method, SubscriberSignature())
        assertThat(mismatch).isPresent()
        mismatch.get().isWarning shouldBe true
    }

    private fun subscriberIn(cls: Class<*>): Method {
        val method = cls.declaredMethods.first { it.annotatedAsSubscriber() }
        return method
    }

    /**
     * Tells if [Subscribe] annotation present in this method.
     */
    private fun Method.annotatedAsSubscriber() = isAnnotationPresent(Subscribe::class.java)

    /**
     * Asserts that the given method matches the [ACCESS_MODIFIER] criterion.
     */
    private fun assertMatches(method: Method) {
        val mismatch = ACCESS_MODIFIER.test(method, SubscriberSignature())
        assertThat(mismatch).isEmpty()
    }
}

/**
 * A public class with `internal` subscribing receptor.
 */
class TfEventSubscriber : AbstractSubscriber() {

    @Subscribe
    internal fun on(@Suppress("UNUSED_PARAMETER") e: CoinTossed) {
        // Do nothing.
    }
}

/**
 * An internal class that declares seemingly public function.
 *
 * The function is effectively `internal` because the class that declares it
 * is `internal`.
 */
internal class TfInternalSubscriber : AbstractSubscriber() {

    @Subscribe
    fun on(@Suppress("UNUSED_PARAMETER") ignored: CoinTossed) {
        // Do nothing.
    }
}

/**
 * An internal class with private subscription receptor,
 * which is a warning for now.
 *
 * Later such a declaration would make the method inaccessible to the generated code.
 */
internal class TfInternalWithPrivate : AbstractSubscriber() {

    @Subscribe
    @Suppress(
        "UnusedPrivateMember",
        "UNUSED_PARAMETER",
        ReceptorRules.SUPPRESSION_ID /* Tests check the access modifier. */
    )
    private fun on(ignored: CoinTossed) {
        // Do nothing.
    }
}

/**
 * A subscriber class with a public method, which makes the method effectively `private`.
 */
private class TfPrivateSubscriber : AbstractSubscriber() {

    @Subscribe
    fun on(@Suppress("UNUSED_PARAMETER") ignored: CoinTossed) {
        // Do nothing.
    }
}
