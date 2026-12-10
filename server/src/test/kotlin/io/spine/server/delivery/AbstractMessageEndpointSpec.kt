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

package io.spine.server.delivery

import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.shouldBe
import io.spine.server.dispatch.DispatchOutcome
import io.spine.server.entity.Repository
import io.spine.server.model.ModelError
import io.spine.server.type.CommandEnvelope
import io.spine.testing.client.TestActorRequestFactory
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("`AbstractMessageEndpoint` should")
internal class AbstractMessageEndpointSpec {

    @Test
    fun `rethrow a model error raised while dispatching instead of returning an error outcome`() {
        val modelError = ModelError("The model is broken.")
        val endpoint = FailingEndpoint(modelError)

        val thrown = shouldThrow<ModelError> {
            endpoint.dispatchTo("target")
        }

        thrown shouldBe modelError
    }
}

/**
 * An endpoint whose dispatching fails with the given exception.
 */
private class FailingEndpoint(
    private val failure: RuntimeException
) : AbstractMessageEndpoint<String, CommandEnvelope>(commandEnvelope()) {

    override fun performDispatch(targetId: String): DispatchOutcome = throw failure

    override fun onDuplicate(target: String, envelope: CommandEnvelope) = Unit

    override fun repository(): Repository<String, *> =
        error("The repository is not used by this endpoint.")
}

private fun commandEnvelope(): CommandEnvelope {
    val factory = TestActorRequestFactory(AbstractMessageEndpointSpec::class.java)
    return CommandEnvelope.of(factory.generateCommand())
}
