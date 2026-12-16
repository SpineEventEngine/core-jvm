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

package io.spine.testing.server.blackbox

import com.google.errorprone.annotations.CanIgnoreReturnValue
import com.google.protobuf.Message
import io.spine.annotation.VisibleForTesting
import io.spine.base.AppQueryMessage
import io.spine.base.CommandMessage
import io.spine.client.AppQueryResponse
import io.spine.core.ErrorCase.INTERNAL_ERROR
import io.spine.core.TenantId
import io.spine.core.UserId
import io.spine.grpc.StreamObservers.errorCaseOf
import io.spine.grpc.StreamObservers.memoizingObserver
import io.spine.server.Application
import io.spine.server.Closeable
import io.spine.server.QueryService
import io.spine.server.serverEnvironment
import io.spine.server.type.CommandClass
import io.spine.testing.client.TestActorRequestFactory
import io.spine.testing.server.query.AppQueryResult
import io.spine.testing.server.query.AppQueryResult.Answered
import io.spine.testing.server.query.AppQueryResult.Refused
import io.spine.testing.server.query.AppQueryResultSubject
import io.spine.time.ZoneId
import io.spine.type.toCompactJson
import io.spine.util.closeAll
import java.lang.System.lineSeparator

/**
 * Tests the Application Queries of an application, which may have several Bounded Contexts.
 *
 * A test prepares the data of the contexts, runs an Application Query, and checks what
 * the reader gets. In Kotlin:
 * ```
 * val app = appBlackBox {
 *     add(boardContext())
 *     add(usersContext())
 *     add(ReadBoardStatsHandler())
 * }
 * app.withActor(alice)
 *     .receivesCommand(createCard)
 * app.context("Users")
 *     .receivesEvent(userLoggedIn)
 *
 * val stats = app.run(readBoardStats)
 *
 * stats.shouldNotBeNull().activeUsers shouldBe 1
 * ```
 * In Java:
 * ```
 * var app = AppBlackBox.from(
 *         Application.newBuilder()
 *                 .add(boardContext())
 *                 .add(usersContext())
 *                 .add(new ReadBoardStatsHandler()));
 * app.withActor(alice)
 *    .receivesCommand(createCard);
 * app.context("Users")
 *    .receivesEvent(userLoggedIn);
 *
 * app.assertAppQuery(readBoardStats)
 *    .hasResponseThat()
 *    .isEqualTo(expectedStats);
 * ```
 *
 * ## Preparing the data
 *
 * The application passes a [command][receivesCommand] to the Bounded Context that handles it,
 * so a test does not name the context. An event is posted to a certain context, which a test
 * obtains with the [context] function. The function returns a [BlackBox], so a test may also
 * check what happened in the context.
 *
 * ## The reader
 *
 * The [tenant][withTenant], the [actor][withActor], and the [time zone][in] apply to
 * the Application Queries, and to the signals that the contexts receive. A test may change
 * them between the calls, for example, to check what another user gets.
 *
 * @see BlackBox
 */
@VisibleForTesting
@Suppress("TooManyFunctions") // Setting up, running, and checking are in one fluent API.
public class AppBlackBox private constructor(
    private val application: Application,
    private val log: ExplainingLog
) : Closeable {

    /**
     * The black boxes of the contexts by the names of the contexts.
     *
     * All of them are created at once, because a black box knows only about the signals
     * that its context dispatches after the black box is created.
     */
    private val boxes: Map<String, BlackBox> =
        application.contexts()
            .map { it.name() }
            .associate { it.value to BlackBox.of(application, it) }

    private val queryService = QueryService.of(application)
    private var actor: Actor = Actor.defaultActor()
    private var tenant: TenantId? = null

    /**
     * Makes the Application Queries, and the signals that the multi-tenant contexts receive,
     * come from the given tenant.
     *
     * Registers the tenant in the [tenant index][Application.tenantIndex] of the application.
     *
     * @throws IllegalStateException If the application has no multi-tenant contexts.
     */
    @CanIgnoreReturnValue
    public fun withTenant(tenant: TenantId): AppBlackBox {
        val multiTenant = boxes.values.filter { it.context().isMultiTenant }
        check(multiTenant.isNotEmpty()) {
            "The application has no multi-tenant contexts, so it cannot operate with" +
                    " the tenant ID `${tenant.toCompactJson()}`."
        }
        multiTenant.forEach { it.withTenant(tenant) }
        this.tenant = tenant
        return this
    }

    /**
     * Makes the Application Queries, and the signals that the contexts receive, come from
     * the given user.
     */
    @CanIgnoreReturnValue
    public fun withActor(user: UserId): AppBlackBox {
        actor = actor.withId(user)
        boxes.values.forEach { it.withActor(user) }
        return this
    }

    /**
     * Sets the time zone of the actor.
     */
    @CanIgnoreReturnValue
    @Suppress("FunctionNaming") // Same as `BlackBox.in()`.
    public fun `in`(zone: ZoneId): AppBlackBox {
        actor = actor.`in`(zone)
        boxes.values.forEach { it.`in`(zone) }
        return this
    }

    /**
     * Obtains the black box of the Bounded Context with the given name.
     *
     * The function returns the same instance for the same name. Closing the returned
     * black box closes the whole application, so a test closes this `AppBlackBox` instead.
     *
     * @throws IllegalArgumentException If the application has no context with this name.
     */
    public fun context(name: String): BlackBox =
        requireNotNull(boxes[name]) {
            "The application has no context named `$name`. Its contexts are:" +
                    " ${boxes.keys.joinToString { "`$it`" }}."
        }

    /**
     * Sends the given command to the Bounded Context that handles it.
     *
     * The test fails if no context of the application handles the command.
     */
    @CanIgnoreReturnValue
    public fun receivesCommand(command: CommandMessage): AppBlackBox {
        val type = CommandClass.of(command)
        val handling = boxes.values.find {
            type in it.context().commandBus().registeredCommandClasses()
        } ?: throw AssertionError(
            "No context of the application handles the command `${type.typeName()}`."
        )
        handling.receivesCommand(command)
        return this
    }

    /**
     * Sends the given commands, in the given order, to the Bounded Contexts that handle them.
     *
     * The test fails if no context of the application handles one of the commands.
     */
    @CanIgnoreReturnValue
    public fun receivesCommands(
        first: CommandMessage,
        second: CommandMessage,
        vararg rest: CommandMessage
    ): AppBlackBox = receivesCommands(listOf(first, second, *rest))

    /**
     * Sends the given commands, in the order of the list, to the Bounded Contexts that
     * handle them.
     *
     * The test fails if no context of the application handles one of the commands.
     */
    @CanIgnoreReturnValue
    public fun receivesCommands(commands: List<CommandMessage>): AppBlackBox {
        commands.forEach { receivesCommand(it) }
        return this
    }

    /**
     * Runs the given Application Query, expecting the application to execute it.
     *
     * The test fails if the application refuses the query, or fails to execute it.
     * The message of the failure has the error case, and what the application wrote to
     * its log about the problem. To check a refusal, use [assertAppQuery].
     *
     * @param R The type of the `Response` message of the Application Query.
     * @param query The `Query` message of the Application Query.
     * @return The response, or `null` if a read-side filter of the application removed it.
     * @throws IllegalStateException If another call of `run()` on this black box has
     *   not returned yet.
     */
    public fun <R : Message> run(query: AppQueryMessage<R>): R? {
        lateinit var result: AppQueryResult
        val explanations = log.explanationsDuring { result = execute(query) }
        return when (val executed = result) {
            is Answered -> {
                @Suppress("UNCHECKED_CAST") // The handler of the query returns `R`.
                executed.response as R?
            }
            is Refused -> throw AssertionError(
                (listOf("The Application Query `${query.descriptorForType.fullName}`" +
                        " was $executed.") + explanations).joinToString(lineSeparator())
            )
        }
    }

    /**
     * Runs the given Application Query, and obtains the subject for checking its result.
     *
     * The subject tells the error case of a refusal. To check what the application wrote
     * about the refusal, give the builder of the application
     * a [RecordingLog][io.spine.testing.server.RecordingLog].
     *
     * @param query The `Query` message of the Application Query.
     */
    public fun assertAppQuery(query: AppQueryMessage<*>): AppQueryResultSubject =
        AppQueryResultSubject.assertResult(execute(query))

    private fun execute(query: AppQueryMessage<*>): AppQueryResult {
        val request = requests().query().appQuery(query)
        // The query is synchronous: the observer has the result when the call returns.
        val observer = memoizingObserver<AppQueryResponse>()
        queryService.execute(request, observer)
        val error = observer.error
        if (error != null) {
            return Refused(errorCaseOf(error).orElse(INTERNAL_ERROR))
        }
        return Answered.of(observer.firstResponse())
    }

    private fun requests(): TestActorRequestFactory =
        tenant?.let { actor.requestsFor(it) } ?: actor.requests()

    override fun isOpen(): Boolean = application.isOpen

    /**
     * Closes the application, together with its contexts and its server environment, and
     * the [clients][BlackBox.clients] of the black boxes of the contexts.
     *
     * Each part is closed even if closing another one fails. Then the first failure is
     * thrown, with the later ones suppressed.
     */
    override fun close() {
        (listOf<AutoCloseable>(application) + boxes.values).closeAll()
    }

    public companion object {

        /**
         * Builds the application with the given builder, and creates the black box over it.
         *
         * If the builder has no server environment, the application gets a new one with
         * the technologies of the [Tests][io.spine.environment.Tests] environment.
         *
         * @param builder The builder to which the contexts and the handlers of
         *   the Application Queries are added.
         * @see appBlackBox
         */
        @JvmStatic
        public fun from(builder: Application.Builder): AppBlackBox {
            if (builder.serverEnvironment == null) {
                builder.setServerEnvironment(serverEnvironment {})
            }
            val log = ExplainingLog(builder.applicationLog ?: PrintingLog)
            builder.setApplicationLog(log)
            return AppBlackBox(builder.build(), log)
        }
    }
}

/**
 * Creates an [AppBlackBox] over the application configured by the given block.
 *
 * Unless the block sets a server environment, the application gets a new one with
 * the technologies of the [Tests][io.spine.environment.Tests] environment.
 *
 * @param block The function that adds the contexts and the handlers of the Application
 *   Queries.
 * @see AppBlackBox.from
 */
public fun appBlackBox(block: Application.Builder.() -> Unit): AppBlackBox =
    AppBlackBox.from(Application.newBuilder().apply(block))
