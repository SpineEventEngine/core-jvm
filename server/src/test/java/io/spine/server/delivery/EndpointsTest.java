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

package io.spine.server.delivery;

import io.spine.server.delivery.given.NoOpEndpoint;
import io.spine.server.type.CommandEnvelope;
import io.spine.testing.client.TestActorRequestFactory;
import io.spine.testing.core.given.GivenUserId;
import io.spine.time.ZoneIds;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.server.delivery.InboxLabel.HANDLE_COMMAND;
import static io.spine.server.delivery.InboxLabel.REACT_UPON_EVENT;

@DisplayName("Delivery endpoints should")
class EndpointsTest {

    @Test
    @DisplayName("be empty by default")
    void beEmpty() {
        var endpoints = new Endpoints<String, CommandEnvelope>();
        assertThat(endpoints.isEmpty()).isTrue();
    }

    @Test
    @DisplayName("allow to append endpoint providers and remember the last one per label")
    void appendEndpoint() {
        var endpoints = new Endpoints<String, CommandEnvelope>();

        var first = noOpEndpoint();
        var second = noOpEndpoint();
        LazyEndpoint<String, CommandEnvelope> firstProvider = envelope -> first;
        LazyEndpoint<String, CommandEnvelope> secondProvider = envelope -> second;

        var label = HANDLE_COMMAND;

        endpoints.add(label, firstProvider);
        checkContains(endpoints, label, first);

        endpoints.add(label, secondProvider);
        checkContains(endpoints, label, second);
    }

    @Test
    @DisplayName("return `Optional.empty()` if no endpoint providers configured for the label")
    void returnEmpty() {
        var endpoints = new Endpoints<String, CommandEnvelope>();
        var result =
                endpoints.get(REACT_UPON_EVENT, cmdEnvelope());
        assertThat(result.isPresent()).isFalse();
    }

    @SuppressWarnings("OptionalGetWithoutIsPresent")    // checked via the Truth API statement.
    private static void checkContains(Endpoints<String, CommandEnvelope> endpoints,
                                      InboxLabel label,
                                      MessageEndpoint<String, CommandEnvelope> endpoint) {
        var someCmdEnvelope = cmdEnvelope();
        var cmdEndpoint =
                endpoints.get(label, someCmdEnvelope);
        assertThat(cmdEndpoint.isPresent()).isTrue();
        assertThat(cmdEndpoint.get()).isEqualTo(endpoint);
    }

    private static CommandEnvelope cmdEnvelope() {
        var commandFactory =
                new TestActorRequestFactory(GivenUserId.generated(), ZoneIds.systemDefault());
        return CommandEnvelope.of(commandFactory.generateCommand());
    }

    private static MessageEndpoint<String, CommandEnvelope> noOpEndpoint() {
        return new NoOpEndpoint();
    }
}
