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

import io.spine.client.AppQueryResponse;
import io.spine.core.UserId;
import io.spine.grpc.MemoizingObserver;
import io.spine.protobuf.AnyPacker;
import io.spine.server.Application;
import io.spine.server.QueryService;
import io.spine.server.ServerEnvironment;
import io.spine.server.app.AppQueryExecutionFailed;
import io.spine.server.given.RecordingLog;
import io.spine.test.client.app.CountActiveUsers;
import io.spine.test.client.board.Card;
import io.spine.test.client.board.CardId;
import io.spine.test.client.board.Context;
import io.spine.test.client.board.command.CreateCard;
import io.spine.testing.client.TestActorRequestFactory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.core.ErrorCase.INTERNAL_ERROR;
import static io.spine.base.Identifier.newUuid;
import static io.spine.grpc.StreamObservers.errorCaseOf;
import static io.spine.grpc.StreamObservers.noOpObserver;

/**
 * Verifies that a handler of Application Queries can be written in Java, added to
 * an application, and executed.
 */
@DisplayName("`AppQueryHandler` should")
class AppQueryHandlerJavaSpec {

    @Test
    @DisplayName("be implemented in Java, added to an application, and executed")
    void beImplementedInJava() {
        var handler = new CardCounter();
        var requests = new TestActorRequestFactory(getClass());
        var observer = new MemoizingObserver<AppQueryResponse>();
        var application = Application.newBuilder()
                .setServerEnvironment(ServerEnvironment.newBuilder().build())
                .add(Context.builder())
                .add(handler)
                .build();
        try (application) {
            var createCard = CreateCard.newBuilder()
                    .setId(CardId.newBuilder().setUuid(newUuid()))
                    .setTitle("Call the handler from Java")
                    .build();
            application.contexts()
                       .get(0)
                       .commandBus()
                       .post(requests.createCommand(createCard), noOpObserver());
            var query = requests.query()
                                .appQuery(CountActiveUsers.Query.getDefaultInstance());

            QueryService.of(application)
                        .execute(query, observer);
        }

        assertThat(observer.getError()).isNull();
        var packed = observer.firstResponse()
                             .getMessage(0);
        var response = AnyPacker.unpack(packed, CountActiveUsers.Response.class);
        assertThat(response.getCount()).isEqualTo(1L);
        assertThat(handler.reader).isEqualTo(requests.actor());
    }

    @Test
    @DisplayName("fail the query if a handler written in Java returns `null`")
    void failOnNullResponse() {
        var handler = new Silent();
        var log = new RecordingLog();
        var observer = new MemoizingObserver<AppQueryResponse>();
        var application = Application.newBuilder()
                .setServerEnvironment(ServerEnvironment.newBuilder().build())
                .setApplicationLog(log)
                .add(Context.builder())
                .add(handler)
                .build();
        try (application) {
            var query = new TestActorRequestFactory(getClass())
                    .query()
                    .appQuery(CountActiveUsers.Query.getDefaultInstance());

            QueryService.of(application)
                        .execute(query, observer);
        }

        var errorCase = errorCaseOf(observer.getError()).orElseThrow();
        assertThat(errorCase).isEqualTo(INTERNAL_ERROR);
        assertThat(log.getEvents()).hasSize(1);
        var failed = (AppQueryExecutionFailed) log.getEvents().get(0);
        assertThat(failed.getReason()).contains(Silent.class.getName());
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
