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

package io.spine.client

import com.google.protobuf.Message
import io.grpc.inprocess.InProcessServerBuilder
import io.grpc.stub.StreamObserver
import io.spine.client.grpc.QueryServiceGrpc
import io.spine.core.Responses
import io.spine.protobuf.AnyPacker
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.TimeUnit.SECONDS

/**
 * An in-process server that has a stub of the query service, and the [client]
 * connected to it.
 *
 * The stub answers every Application Query with the status `OK` and the messages that
 * the given function returns. It does not serve the queries of entity states.
 *
 * @param configureClient Configures the builder of the [client], for example,
 *   with a tenant.
 * @param answer Returns the messages for the answer to the given Application Query.
 */
internal class StubQueryServer(
    configureClient: Client.Builder.() -> Unit = {},
    private val answer: (AppQuery) -> List<Message>
) : AutoCloseable {

    private val name = InProcessServerBuilder.generateName()

    /**
     * The Application Queries that the stub received, in their order.
     */
    val executed: MutableList<AppQuery> = CopyOnWriteArrayList()

    private val server = InProcessServerBuilder.forName(name)
        .directExecutor()
        .addService(QueryStub())
        .build()
        .start()

    /**
     * The client connected to this server.
     */
    val client: Client = Client.inProcess(name)
        .shutdownTimeout(0, SECONDS)
        .apply(configureClient)
        .build()

    override fun close() {
        client.shutdown()
        server.shutdownNow()
    }

    private inner class QueryStub : QueryServiceGrpc.QueryServiceImplBase() {

        override fun execute(
            request: AppQuery,
            responseObserver: StreamObserver<AppQueryResponse>
        ) {
            executed += request
            val response = AppQueryResponse.newBuilder()
                .setResponse(Responses.ok())
                .addAllMessage(answer(request).map(AnyPacker::pack))
                .build()
            responseObserver.onNext(response)
            responseObserver.onCompleted()
        }
    }
}
