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

package io.spine.test.client.users

import io.spine.core.UserId
import io.spine.server.aggregate.Aggregate
import io.spine.server.command.Assign
import io.spine.test.client.users.command.ChangePassword
import io.spine.test.client.users.event.PasswordChanged
import io.spine.test.client.users.event.passwordChanged

internal class UserAccountAggregate : Aggregate<UserId, UserAccount, UserAccount.Builder>() {

    /**
     * This is a naïve implementation of password change handling.
     *
     * Real world apps should handle it by checking the current password,
     * the strength of the password, the history, etc.
     */
    @Assign
    fun handle(c: ChangePassword): PasswordChanged =
        passwordChanged {
            user = c.user
        }
}
