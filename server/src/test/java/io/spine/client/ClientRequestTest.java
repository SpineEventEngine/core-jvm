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
import io.spine.base.EntityState;
import io.spine.base.EventMessage;
import io.spine.server.BoundedContextBuilder;
import io.spine.test.client.ClientTestContext;
import io.spine.test.client.users.ActiveUsers;
import io.spine.test.client.users.UserAccount;
import io.spine.test.client.users.command.LogInUser;
import io.spine.test.client.users.event.UserLoggedIn;
import io.spine.testing.core.given.GivenUserId;
import io.spine.testing.logging.mute.MuteLogging;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;

@MuteLogging
@DisplayName("`ClientRequest` should")
class ClientRequestTest extends AbstractClientTest {

    private ClientRequest request;

    @Override
    protected ImmutableList<BoundedContextBuilder> contexts() {
        return ImmutableList.of(ClientTestContext.users());
    }

    @BeforeEach
    void createRequest() {
        request = client().asGuest();
    }

    @Nested
    @DisplayName("initiate")
    class Initiate {

        @Test
        @DisplayName("`CommandRequest`")
        void command() {
            var msg = LogInUser.newBuilder()
                    .setUser(GivenUserId.generated())
                    .build();

            var commandRequest = request.command(msg);
            assertThat(commandRequest.message())
                    .isEqualTo(msg);
        }

        @Test
        @DisplayName("`SubscriptionRequest`")
        void subscription() {
            Class<? extends EntityState<?>> messageType = UserAccount.class;
            var subscriptionRequest =
                    request.subscribeTo(messageType);

            assertThat(subscriptionRequest.messageType())
                    .isEqualTo(messageType);
        }

        @Test
        @DisplayName("`EventSubscriptionRequest`")
        void eventSubscription() {
            Class<? extends EventMessage> eventType = UserLoggedIn.class;
            var eventSubscriptionRequest =
                    request.subscribeToEvent(eventType);

            assertThat(eventSubscriptionRequest.messageType())
                    .isEqualTo(eventType);
        }
    }

    @Test
    @DisplayName("run `EntityQuery`")
    void runEntityQuery() {
        var query = ActiveUsers.query().build();
        var results = request.run(query);
        assertThat(results).isNotNull();
    }
}
