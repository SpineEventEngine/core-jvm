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

package io.spine.client;

import com.google.common.collect.ImmutableList;
import io.spine.core.EventContext;
import io.spine.core.UserId;
import io.spine.server.BoundedContextBuilder;
import io.spine.test.client.ClientTestContext;
import io.spine.test.client.users.command.LogInUser;
import io.spine.test.client.users.command.LogOutUser;
import io.spine.test.client.users.event.UserLoggedIn;
import io.spine.testing.core.given.GivenUserId;
import io.spine.testing.logging.mute.MuteLogging;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.client.CompositeEventFilter.all;
import static io.spine.client.EventFilter.eq;

@DisplayName("`EventSubscriptionRequest` should")
class EventSubscriptionRequestTest extends AbstractClientTest {

    private CommandRequest commandRequest;
    private UserId userId;

    /** Registers which event consumers were called. */
    private final ConsumerCallCounter counter = new ConsumerCallCounter();

    @Override
    protected ImmutableList<BoundedContextBuilder> contexts() {
        return ImmutableList.of(ClientTestContext.users());
    }

    @BeforeEach
    void createCommandRequest() {
        counter.clear();
        userId = GivenUserId.generated();
        var cmd = LogInUser.newBuilder()
                .setUser(userId)
                .build();
        commandRequest =
                client().asGuest()
                        .command(cmd);
    }

    @AfterEach
    void clearCounter() {
        counter.clear();
    }

    @MuteLogging
    @Test
    @DisplayName("allow to receive event messages")
    void observeEventMessage() {
        client().asGuest()
                .subscribeToEvent(UserLoggedIn.class)
                .observe(counter::add)
                .post();
        commandRequest.postAndForget();

        assertThat(counter.contains(UserLoggedIn.class))
            .isTrue();
    }

    @MuteLogging
    @Nested
    @DisplayName("allow to receive event messages, filtering by")
    class Filtering {

        private final List<UserLoggedIn> received = new ArrayList<>();

        @Test
        @DisplayName("event message field")
        void byMessageField() {
            subscribeWith(eq(UserLoggedIn.Field.user(), userId));

            logIn(GivenUserId.generated(), client().asGuest());
            assertThat(received).isEmpty();

            commandRequest.postAndForget();
            assertReceivedLogInOf(userId);
        }

        @Test
        @DisplayName("context fields")
        void byContextField() {
            var guestUser = client().asGuest()
                                    .user();
            subscribeWith(eq(EventContext.Field.pastMessage()
                                               .actorContext()
                                               .actor(), guestUser));

            logIn(GivenUserId.generated(), client().onBehalfOf(GivenUserId.generated()));
            assertThat(received).isEmpty();

            commandRequest.postAndForget();
            assertReceivedLogInOf(userId);
        }

        @Test
        @DisplayName("both message and context fields")
        void byBothFields() {
            var guestUser = client().asGuest()
                                    .user();
            client().asGuest()
                    .subscribeToEvent(UserLoggedIn.class)
                    .where(all(eq(UserLoggedIn.Field.user(), userId),
                               eq(EventContext.Field.pastMessage()
                                                    .actorContext()
                                                    .actor(), guestUser)))
                    .observe(e -> received.add(e))
                    .post();

            logIn(GivenUserId.generated(), client().asGuest());
            logIn(userId, client().onBehalfOf(GivenUserId.generated()));
            assertThat(received).isEmpty();

            // A user who is already logged in cannot log in again.
            logOut(userId);
            commandRequest.postAndForget();
            assertReceivedLogInOf(userId);
        }

        private void subscribeWith(EventFilter filter) {
            client().asGuest()
                    .subscribeToEvent(UserLoggedIn.class)
                    .where(filter)
                    .observe(e -> received.add(e))
                    .post();
        }

        private void logIn(UserId user, ClientRequest request) {
            var cmd = LogInUser.newBuilder()
                    .setUser(user)
                    .build();
            request.command(cmd)
                   .postAndForget();
        }

        private void logOut(UserId user) {
            var cmd = LogOutUser.newBuilder()
                    .setUser(user)
                    .build();
            client().asGuest()
                    .command(cmd)
                    .postAndForget();
        }

        private void assertReceivedLogInOf(UserId user) {
            assertThat(received).hasSize(1);
            assertThat(received.get(0).getUser()).isEqualTo(user);
        }
    }
}
