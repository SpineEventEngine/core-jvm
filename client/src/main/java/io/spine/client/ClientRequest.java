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
import com.google.protobuf.Message;
import io.spine.base.AppQueryMessage;
import io.spine.base.CommandMessage;
import io.spine.base.EntityState;
import io.spine.base.EventMessage;
import io.spine.core.UserId;
import io.spine.query.EntityQuery;
import org.jspecify.annotations.Nullable;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.type.PubPreconditions.requirePublished;

/**
 * Entry point for creating client requests.
 *
 * <p>An instance of this class is obtained via
 * {@link Client#onBehalfOf(UserId)} or {@link Client#asGuest()} methods and then used for creating
 * a specific client request e.g. for {@linkplain ClientRequest#command(CommandMessage) posting
 * a command}.
 *
 * <p>A client request may be customized using fluent API provided by the classes derived
 * from {@link ClientRequestBase}.
 *
 * <p>Some features such as running an {@link EntityQuery} or
 * an {@linkplain #run(AppQueryMessage) Application Query} are available
 * {@linkplain #run(EntityQuery) directly from this class}.
 *
 * @see Client
 */
// we want to have DSL for calls encapsulated in this class.
public class ClientRequest extends ClientRequestBase {

    /**
     * Creates a new instance with the given user ID and the reference to
     * the {@code client} instance that is going to send the request.
     */
    ClientRequest(UserId user, Client client) {
        super(user, client);
    }

    /**
     * Creates a builder for customizing command request.
     */
    public CommandRequest command(CommandMessage c) {
        checkNotNull(c);
        requirePublished(c);
        return new CommandRequest(this, c);
    }

    /**
     * Creates a builder for customizing subscription for the passed entity state type.
     */
    public <S extends EntityState<?>> SubscriptionRequest<S> subscribeTo(Class<S> type) {
        checkNotNull(type);
        requirePublished(type);
        return new SubscriptionRequest<>(this, type);
    }

    /**
     * Creates a builder for customizing subscription for the passed event type.
     */
    public <E extends EventMessage> EventSubscriptionRequest<E> subscribeToEvent(Class<E> type) {
        checkNotNull(type);
        requirePublished(type);
        return new EventSubscriptionRequest<>(this, type);
    }

    /**
     * Creates a builder of one subscription to several targets: events and entity states,
     * of one or more types.
     *
     * @see TopicRequest
     */
    public TopicRequest subscribe() {
        return new TopicRequest(this);
    }

    /**
     * Runs the {@link EntityQuery} and returns the matched entity states.
     *
     * <p>Usage example:
     * <pre>
     *
     * Customer.Query query = Customer.query()
     *              .id().in(westCoastCustomerIds())
     *              .type().is(CustomerType.PERMANENT)
     *              .discountPercent().is(10)
     *              .companySize().is(Company.Size.SMALL)
     *              .sortAscendingBy(name())
     *              .limit(20)
     *              .build();
     *{@literal ImmutableList<Customer> customers = client.onBehalfOf(currentUser).run(query);}
     * </pre>
     *
     * @param <S>
     *         the type of the entity state for which the query is run
     */
    public <S extends EntityState<?>> ImmutableList<S> run(EntityQuery<?, S, ?> query) {
        requirePublished(query.subject().recordType());
        var request = new QueryRequest<>(this, query);
        var results = request.run();
        return results;
    }

    /**
     * Runs the Application Query with the given {@code Query} message, and returns
     * its {@code Response}.
     *
     * <p>An Application Query is a read that the application declares itself, as
     * the messages {@code Query} and {@code Response} nested in one message. The server
     * finds the handler of the query by the type of the {@code Query} message.
     *
     * <p>Usage example in Kotlin:
     * <pre>{@code
     * val query = ReadBoardStatsKt.query {
     *     board = boardId
     * }
     * val stats: ReadBoardStats.Response? = client.onBehalfOf(currentUser).run(query)
     * }</pre>
     *
     * <p>In Java:
     * <pre>{@code
     * var query = ReadBoardStats.Query.newBuilder()
     *         .setBoard(boardId)
     *         .build();
     * ReadBoardStats.Response stats = client.onBehalfOf(currentUser).run(query);
     * }</pre>
     *
     * <p>If the server refuses the query, or fails to execute it, the call throws
     * {@link io.grpc.StatusRuntimeException}. Its
     * {@linkplain io.spine.grpc.StreamObservers#errorCaseOf(Throwable) error case} tells
     * the kind of the problem.
     *
     * @param query
     *         the {@code Query} message of the Application Query
     * @param <R>
     *         the type of the {@code Response} message of the Application Query
     * @return the response, or {@code null} if the server has a read-side filter that
     *         removed the response
     * @throws IllegalArgumentException
     *         if the given message is not declared as the {@code Query} message of
     *         an Application Query, with a {@code Response} message beside it
     */
    public <R extends Message> @Nullable R run(AppQueryMessage<R> query) {
        checkNotNull(query);
        requirePublished(query);
        var request = new AppQueryRequest<>(this, query);
        var response = request.run();
        return response;
    }
}
