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

package io.spine.testing.server.blackbox;

import io.spine.core.UserId;
import io.spine.server.Application;
import io.spine.test.client.app.CountActiveUsers;
import io.spine.test.client.app.CountActiveUsersHandler;
import io.spine.test.client.app.ReadBoardStats;
import io.spine.test.client.users.command.LogInUser;
import io.spine.test.client.users.event.UserLoggedIn;
import io.spine.time.ZoneIds;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.core.ErrorCase.UNSUPPORTED_REQUEST;
import static io.spine.test.client.board.CardStatus.OPEN;

@DisplayName("`AppBlackBox` in Java should")
class AppBlackBoxJavaSpec {

    private static final String USERS = io.spine.test.client.users.Context.NAME;

    private AppBlackBox app;

    @BeforeEach
    void createApplication() {
        app = AppBlackBox.from(
                Application.newBuilder()
                        .add(io.spine.test.client.board.Context.builder())
                        .add(io.spine.test.client.users.Context.builder())
                        .add(new CountActiveUsersHandler()));
    }

    @AfterEach
    void closeApplication() {
        app.close();
    }

    @Test
    @DisplayName("run an Application Query, returning its typed response")
    void runQuery() {
        app.withActor(user("Alice"))
           .in(ZoneIds.of("Europe/Lisbon"))
           .receivesCommands(logIn("Alice"), logIn("Bob"));
        app.context(USERS)
           .receivesEvent(UserLoggedIn.newBuilder()
                                  .setUser(user("Carol"))
                                  .build());

        var response = app.run(CountActiveUsers.Query.getDefaultInstance());

        assertThat(response).isNotNull();
        assertThat(response.getCount()).isEqualTo(3);
    }

    @Test
    @DisplayName("provide the subject for the result of an Application Query")
    void assertQuery() {
        app.receivesCommand(logIn("Alice"));

        app.assertAppQuery(CountActiveUsers.Query.getDefaultInstance())
           .hasResponseThat()
           .isEqualTo(CountActiveUsers.Response.newBuilder()
                              .setCount(1)
                              .build());
        app.assertAppQuery(ReadBoardStats.Query.newBuilder()
                                   .setStatus(OPEN)
                                   .build())
           .isRefusedWith(UNSUPPORTED_REQUEST);
    }

    private static LogInUser logIn(String name) {
        return LogInUser.newBuilder()
                .setUser(user(name))
                .build();
    }

    private static UserId user(String name) {
        return UserId.newBuilder()
                .setValue(name)
                .build();
    }
}
