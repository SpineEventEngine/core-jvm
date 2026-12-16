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

package io.spine.server.query;

import io.spine.core.UserId;
import io.spine.server.Application;
import io.spine.server.app.AppQueryExecutionFailed;
import io.spine.test.client.app.CountActiveUsers;
import io.spine.test.client.board.Card;
import io.spine.test.client.board.CardId;
import io.spine.test.client.board.Context;
import io.spine.test.client.board.command.CreateCard;
import io.spine.testing.core.given.GivenUserId;
import io.spine.testing.server.RecordingLog;
import io.spine.testing.server.blackbox.AppBlackBox;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.base.Identifier.newUuid;
import static io.spine.core.ErrorCase.INTERNAL_ERROR;

/**
 * Verifies that a handler of Application Queries can be written in Java, added to
 * an application, and executed.
 */
@DisplayName("`AppQueryHandler` should")
class AppQueryHandlerJavaSpec {

    private static final CountActiveUsers.Query QUERY =
            CountActiveUsers.Query.getDefaultInstance();

    @Test
    @DisplayName("be implemented in Java, added to an application, and executed")
    void beImplementedInJava() {
        var handler = new CardCounter();
        var reader = GivenUserId.generated();
        var createCard = CreateCard.newBuilder()
                .setId(CardId.newBuilder().setUuid(newUuid()))
                .setTitle("Call the handler from Java")
                .build();
        var builder = Application.newBuilder()
                .add(Context.builder())
                .add(handler);
        try (var app = AppBlackBox.from(builder)) {
            app.withActor(reader)
               .receivesCommand(createCard)
               .assertAppQuery(QUERY)
               .hasResponseThat()
               .isEqualTo(CountActiveUsers.Response.newBuilder()
                                  .setCount(1)
                                  .build());
        }
        assertThat(handler.reader).isEqualTo(reader);
    }

    @Test
    @DisplayName("fail the query if a handler written in Java returns `null`")
    void failOnNullResponse() {
        var log = new RecordingLog();
        var builder = Application.newBuilder()
                .setApplicationLog(log)
                .add(Context.builder())
                .add(new Silent());
        try (var app = AppBlackBox.from(builder)) {
            app.assertAppQuery(QUERY)
               .isRefusedWith(INTERNAL_ERROR);
        }
        assertThat(log.getEvents()).hasSize(1);
        var failed = (AppQueryExecutionFailed) log.getEvents().get(0);
        assertThat(failed.getReason()).contains("`" + Silent.class.getCanonicalName() + "`");
        assertThat(failed.getError().getMessage()).contains("returned `null`");
    }

    /**
     * Answers the {@code CountActiveUsers} queries with the number of the cards of the board,
     * and remembers who ran the last query.
     */
    private static final class CardCounter
            extends AppQueryHandler<CountActiveUsers.Query, CountActiveUsers.Response> {

        private UserId reader;

        @Override
        public CountActiveUsers.Response execute(CountActiveUsers.Query query,
                                                 AppQueryContext context) {
            reader = context.getActorContext()
                            .getActor();
            var cards = context.run(Card.query().build());
            return CountActiveUsers.Response.newBuilder()
                    .setCount(cards.size())
                    .build();
        }
    }

    /**
     * Returns {@code null} instead of a response, which the Kotlin declaration of
     * the method does not allow, and the Java compiler does not check.
     */
    private static final class Silent
            extends AppQueryHandler<CountActiveUsers.Query, CountActiveUsers.Response> {

        @Override
        public CountActiveUsers.Response execute(CountActiveUsers.Query query,
                                                 AppQueryContext context) {
            return null;
        }
    }
}
