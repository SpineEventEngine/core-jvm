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

package io.spine.test.client.users;

import io.spine.core.UserId;
import io.spine.server.command.Assign;
import io.spine.server.procman.ProcessManager;
import io.spine.server.tuple.Pair;
import io.spine.test.client.users.command.LogInUser;
import io.spine.test.client.users.command.LogOutUser;
import io.spine.test.client.users.event.UserAccountCreated;
import io.spine.test.client.users.event.UserLoggedIn;
import io.spine.test.client.users.event.UserLoggedOut;
import io.spine.test.client.users.rejection.UserAlreadyLoggedIn;

/**
 * Performs login/logout operations and keeps the login status of the user.
 */
final class LoginProcess extends ProcessManager<UserId, LoginStatus, LoginStatus.Builder>  {

    @Assign
    Pair<UserLoggedIn, UserAccountCreated> on(LogInUser c) throws UserAlreadyLoggedIn {
        var user = c.getUser();
        var state = state();
        if (state.getUser().equals(user) && state.getLoggedIn()) {
            throw UserAlreadyLoggedIn.newBuilder()
                    .setUser(user)
                    .build();
        }
        builder().setUser(user)
                 .setLoggedIn(true)
                 .setUserId(user.getValue());
        return Pair.of(
                UserLoggedIn.newBuilder()
                        .setUser(user)
                        .build(),
                UserAccountCreated.newBuilder()
                        .setUser(user)
                        .build()
        );
    }

    @Assign
    UserLoggedOut on(LogOutUser c) {
        builder().setLoggedIn(false);
        return UserLoggedOut.newBuilder()
                .setUser(c.getUser())
                .build();
    }
}
