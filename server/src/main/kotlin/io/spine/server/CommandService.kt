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

package io.spine.server

import com.google.common.collect.ImmutableList
import com.google.protobuf.Message
import io.grpc.BindableService
import io.grpc.stub.StreamObserver
import io.spine.base.Error
import io.spine.base.EventMessage
import io.spine.client.grpc.CommandServiceGrpc
import io.spine.core.Ack
import io.spine.core.Command
import io.spine.core.ErrorCase
import io.spine.core.ErrorCase.INTERNAL_ERROR
import io.spine.core.Origin
import io.spine.core.TenantId
import io.spine.logging.WithLogging
import io.spine.server.app.RefusedRequest
import io.spine.server.bus.causedError
import io.spine.system.server.event.CommandPostingFailed
import io.spine.type.TypeUrl

/**
 * The `CommandService` provides a synchronous way to post commands
 * to the application backend.
 *
 * This class is an implementation of a corresponding gRPC service.
 * Hence, the public API of this class is dictated by
 * the [generated code][CommandServiceGrpc].
 *
 * Commands are sent to the application backend by an instance
 * of the [Client][io.spine.client.Client] class.
 *
 * The service posts commands to the Bounded Contexts of an [Application].
 * A command to a multi-tenant context is posted only if its tenant is registered in
 * the [tenant index][Application.tenantIndex] of the application.
 */
public class CommandService private constructor(
    types: TypeDictionary,
    application: Application
) : CommandServiceGrpc.CommandServiceImplBase(), WithLogging {

    private val impl = CommandServiceImpl(this, types, application)

    /**
     * Posts the command to `CommandBus`.
     *
     * A command that is not accepted is answered with an acknowledgement that carries only
     * the [kind][ErrorCase] of the problem. The details of the problem stay on
     * the server side. A command of a tenant that is not registered in the application is
     * answered with [TENANT_ERROR][ErrorCase.TENANT_ERROR].
     *
     * An unexpected failure on the server side fails the call with
     * the [INTERNAL_ERROR][ErrorCase.INTERNAL_ERROR] error case instead, because
     * the command may have been acknowledged already.
     *
     * @param command The command to post. A `null` command, which only a Java caller can
     *   pass, fails the call with the [INVALID_REQUEST][ErrorCase.INVALID_REQUEST] error case,
     *   because it has no ID to acknowledge.
     * @param observer The observer for the acknowledgement of the command.
     */
    override fun post(command: Command?, observer: StreamObserver<Ack>) {
        impl.serve(command, observer, null)
    }

    @Suppress("TooManyFunctions") // Implements the abstract methods of `ServiceDelegate`.
    private class CommandServiceImpl(
        service: BindableService,
        types: TypeDictionary,
        application: Application
    ) : ServiceDelegate<Command, Ack>(service, types, application) {

        /**
         * Obtains the type of the command message.
         *
         * Reads the type URL of the packed command message, and does not unpack it.
         * So a command of a type internal to the server, or unknown to it, is refused alike,
         * whatever its message holds.
         */
        override fun enclosedMessageTypes(request: Command): ImmutableList<TypeUrl> {
            val typeUrl = request.message.typeUrl
            return ImmutableList.of(TypeUrl.parse(typeUrl))
        }

        override fun serve(
            context: BoundedContext,
            request: Command,
            observer: StreamObserver<Ack>,
            params: Any?
        ) {
            context.commandBus().post(request, observer)
        }

        override fun tenantOf(request: Command): TenantId = request.tenant()

        override fun originOf(request: Command): Origin = request.asMessageOrigin()

        override fun idOf(request: Command): Message = request.id

        override fun refusedRequest(request: Command): RefusedRequest =
            RefusedRequest.newBuilder()
                .setCommand(request)
                .build()

        /**
         * Returns `null`, since the `CommandBus` of the bounded context checks
         * the tenant of the command, including the commands posted from within the server.
         */
        override fun tenantNotSpecified(request: Command): EventMessage? = null

        /**
         * Returns `null`, since the `CommandBus` of the bounded context checks
         * the tenant of the command, including the commands posted from within the server.
         */
        override fun tenantNotExpected(request: Command, tenant: TenantId): EventMessage? = null

        override fun failureEvent(request: Command, error: Error): EventMessage =
            CommandPostingFailed.newBuilder()
                .setId(request.id)
                .setError(error)
                .build()

        /**
         * Since a command can be handled by only one bounded context, responds with
         * the acknowledgement of [UNSUPPORTED_REQUEST][ErrorCase.UNSUPPORTED_REQUEST].
         */
        override fun serveNoContext(
            request: Command,
            observer: StreamObserver<Ack>,
            params: Any?
        ) {
            refuseNotServed(request, observer)
        }

        /**
         * Responds with the acknowledgement that carries the error case.
         *
         * [INTERNAL_ERROR][ErrorCase.INTERNAL_ERROR] fails the call instead,
         * because the bus may have acknowledged the command already. A `null` request
         * fails the call too, because it has no ID to acknowledge.
         */
        override fun respondWithError(
            request: Command?,
            errorCase: ErrorCase,
            observer: StreamObserver<Ack>
        ) {
            if (request == null || errorCase == INTERNAL_ERROR) {
                super.respondWithError(request, errorCase, observer)
                return
            }
            val response = request.id.causedError(errorCase)
            observer.onNext(response)
            observer.onCompleted()
        }
    }

    public companion object {

        /**
         * Creates the service that posts commands to the Bounded Contexts
         * of the given application.
         */
        @JvmStatic
        public fun of(application: Application): CommandService {
            val dictionary = TypeDictionary.newBuilder()
            application.contexts().forEach { context ->
                dictionary.putAll(context) { it.commandTypes() }
            }
            return CommandService(dictionary.build(), application)
        }
    }
}
