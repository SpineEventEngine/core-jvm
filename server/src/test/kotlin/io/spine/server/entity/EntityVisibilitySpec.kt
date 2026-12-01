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

package io.spine.server.entity

import com.google.common.testing.NullPointerTester
import io.kotest.matchers.shouldBe
import io.spine.base.EntityState
import io.spine.option.EntityOption.Visibility
import io.spine.option.EntityOption.Visibility.INTERNAL
import io.spine.option.EntityOption.Visibility.PUBLIC
import io.spine.test.entity.AccountDetails
import io.spine.test.entity.LastSeen
import io.spine.test.entity.Password
import io.spine.test.entity.UserActivity
import io.spine.test.entity.UserFeed
import io.spine.test.entity.UserPreferences
import io.spine.test.entity.UserProfile
import io.spine.test.entity.UserSignIn
import io.spine.testing.ClassTest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("`EntityVisibility` should")
internal class EntityVisibilitySpec : ClassTest<EntityVisibility>(EntityVisibility::class.java) {

    @Test
    fun `not accept 'null' 'Visibility' values`() {
        NullPointerTester().testAllPublicInstanceMethods(visibilityOf(Password::class.java))
    }

    @Nested inner class
    `report 'PUBLIC'` {

        @Test
        fun `for an aggregate that declares no visibility`() =
            assertPublic(Password::class.java)

        @Test
        fun `for a projection that declares no visibility`() =
            assertPublic(UserFeed::class.java)

        @Test
        fun `for a state that declares it`() =
            assertPublic(UserProfile::class.java)

        @Test
        fun `for the deprecated 'QUERY'`() =
            assertPublic(AccountDetails::class.java)

        @Test
        fun `for the deprecated 'SUBSCRIBE'`() =
            assertPublic(UserActivity::class.java)

        @Test
        fun `for the deprecated 'FULL'`() =
            assertPublic(LastSeen::class.java)
    }

    @Nested inner class
    `report 'INTERNAL'` {

        @Test
        fun `for a state that declares it`() =
            assertInternal(UserPreferences::class.java)

        @Test
        fun `for the deprecated 'NONE'`() =
            assertInternal(UserSignIn::class.java)
    }

    @Test
    @Suppress("DEPRECATION") // Reason: checks the mapping of the deprecated levels.
    fun `count a deprecated level as the level it is treated as`() {
        val public = visibilityOf(LastSeen::class.java)
        public.matches(Visibility.DEFAULT) shouldBe true
        public.matches(Visibility.FULL) shouldBe true
        public.matches(Visibility.QUERY) shouldBe true
        public.matches(Visibility.SUBSCRIBE) shouldBe true
        public.matches(Visibility.NONE) shouldBe false

        val internal = visibilityOf(UserSignIn::class.java)
        internal.matches(Visibility.NONE) shouldBe true
        internal.matches(Visibility.FULL) shouldBe false
    }

    @Test
    fun `count an unknown level as 'INTERNAL'`() {
        visibilityOf(UserSignIn::class.java).matches(Visibility.UNRECOGNIZED) shouldBe true
        visibilityOf(LastSeen::class.java).matches(Visibility.UNRECOGNIZED) shouldBe false
    }

    @Test
    fun `print the level it counts as`() {
        visibilityOf(LastSeen::class.java).toString() shouldBe PUBLIC.name
        visibilityOf(UserSignIn::class.java).toString() shouldBe INTERNAL.name
    }

    private fun assertPublic(stateClass: Class<out EntityState<*>>) {
        val visibility = visibilityOf(stateClass)
        visibility.isPublic() shouldBe true
        visibility.isInternal() shouldBe false
        visibility.matches(PUBLIC) shouldBe true
    }

    private fun assertInternal(stateClass: Class<out EntityState<*>>) {
        val visibility = visibilityOf(stateClass)
        visibility.isInternal() shouldBe true
        visibility.isPublic() shouldBe false
        visibility.matches(INTERNAL) shouldBe true
    }

    private fun visibilityOf(stateClass: Class<out EntityState<*>>): EntityVisibility =
        EntityVisibility.of(stateClass).orElseThrow()
}
