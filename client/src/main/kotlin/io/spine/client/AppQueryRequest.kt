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
import io.grpc.Status.Code.UNKNOWN
import io.grpc.StatusRuntimeException
import io.grpc.protobuf.StatusProto
import io.spine.base.AppQueryMessage
import io.spine.core.Response
import io.spine.core.Status
import io.spine.protobuf.AnyPacker
import io.spine.type.TypeName
import com.google.rpc.Status as RpcStatus

/**
 * Runs an Application Query, and obtains its response.
 *
 * @param R The type of the `Response` message of the Application Query.
 * @param parent The request that tells on behalf of which user the query runs, and which
 *   client sends it.
 * @param message The `Query` message of the Application Query.
 * @throws IllegalArgumentException If the message is not declared as the `Query` message
 *   of an Application Query, with a `Response` message beside it.
 */
internal class AppQueryRequest<R : Message>(
    parent: ClientRequest,
    private val message: AppQueryMessage<R>
) : ClientRequestBase(parent) {

    /**
     * The type of the `Response` message declared beside the [message].
     */
    private val responseType: TypeName = responseTypeOf(message)

    /**
     * Sends the query to the server, and waits for the answer.
     *
     * @return The response, or `null` if the answer has no message, because a read-side
     *   filter of the server removed the response.
     * @throws StatusRuntimeException If the server refuses the query, or fails to execute
     *   it. The server tells it by failing the call, or in the status of the answer.
     * @throws IllegalStateException If the answer has no status, more than one message,
     *   or a message of a type other than the `Response` declared for the query.
     */
    fun run(): R? {
        val query = client().requestOf(user())
            .query()
            .appQuery(message)
        val answer = client().execute(query)
        checkExecuted(answer.response)
        val answers = answer.messageList
        check(answers.size <= 1) {
            "The answer to the Application Query `${message.typeName()}` must have at most" +
                    " one message. Got: ${answers.size}."
        }
        val packed = answers.firstOrNull() ?: return null
        val type = TypeName.ofEnclosed(packed)
        check(type == responseType) {
            "The answer to the Application Query `${message.typeName()}` must have" +
                    " a message of the type `$responseType`. Got: `$type`."
        }
        @Suppress("UNCHECKED_CAST") // The type of the message is checked above.
        return AnyPacker.unpack(packed) as R
    }

    /**
     * Checks that the given status of the answer tells that the server executed the query.
     *
     * A server reports a problem by failing the call. A server may also complete the call,
     * and report the problem in the status of the answer. Then this function throws
     * the exception that carries the error case in the same way, so that the caller of
     * [run] handles both cases alike.
     *
     * @throws StatusRuntimeException If the status reports an error.
     * @throws IllegalStateException If the answer has no status.
     */
    private fun checkExecuted(response: Response) {
        if (response.isOk) {
            return
        }
        check(response.isError) {
            "The answer to the Application Query `${message.typeName()}` must have" +
                    " a status."
        }
        throw failureWith(response.status)
    }
}

/**
 * Creates the exception telling that the server answered an Application Query with
 * the given error status.
 *
 * The exception carries the status in the same way as the exception of a failed call
 * does, so that [errorCaseOf][io.spine.grpc.StreamObservers.errorCaseOf] reads the error
 * case from it. The gRPC code is `UNKNOWN`, because the server did not fail the call
 * and so gave no code.
 */
private fun failureWith(status: Status): StatusRuntimeException {
    val reported = RpcStatus.newBuilder()
        .setCode(UNKNOWN.value())
        .setMessage(
            "The server answered the Application Query with the error `${status.errorCase}`."
        )
        .addDetails(AnyPacker.pack(status))
        .build()
    return StatusProto.toStatusRuntimeException(reported)
}

/**
 * Obtains the full name of the Protobuf type of this message.
 */
private fun Message.typeName(): String = descriptorForType.fullName

/**
 * Obtains the type of the `Response` message declared beside the given `Query` message
 * of an Application Query.
 *
 * @throws IllegalArgumentException If the given message is not nested in another one,
 *   or the enclosing message has no nested message named `Response`.
 */
private fun responseTypeOf(query: AppQueryMessage<*>): TypeName {
    val response = query.descriptorForType
        .containingType
        ?.findNestedTypeByName("Response")
    requireNotNull(response) {
        "The message `${query.typeName()}` is not the `Query` message of an Application" +
                " Query: there is no `Response` message declared beside it."
    }
    return TypeName.from(response)
}
