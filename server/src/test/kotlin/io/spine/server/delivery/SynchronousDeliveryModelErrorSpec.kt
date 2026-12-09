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
import io.spine.grpc.StreamObservers.noOpObserver
import io.spine.server.BoundedContext
import io.spine.server.BoundedContextBuilder
import io.spine.server.command.Assign
import io.spine.server.model.ModelError
import io.spine.server.procman.ProcessManager
import io.spine.server.procman.ProcessManagerRepository
import io.spine.test.tryalter.Stock
import io.spine.test.tryalter.command.ReplenishStock
import io.spine.test.tryalter.command.replenishStock
import io.spine.test.tryalter.event.StockReplenished
import io.spine.test.tryalter.event.stockReplenished
import io.spine.testing.client.TestActorRequestFactory
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Synchronous `Delivery` should")
internal class SynchronousDeliveryModelErrorSpec {

    private val requestFactory = TestActorRequestFactory(javaClass)
    private val context: BoundedContext = BoundedContextBuilder.assumingTests()
        .add(UncreatableKeeperRepo())
        .build()

    @AfterEach
    fun closeContext() {
        context.close()
    }

    @Test
    fun `propagate a model error raised when creating the target entity`() {
        val command = requestFactory.command().create(
            replenishStock {
                stock = "uncreatable"
                quantity = 1
            }
        )

        shouldThrow<ModelError> {
            context.commandBus().post(command, noOpObserver())
        }
    }
}

/**
 * A process manager that the framework cannot create, because it has neither
 * a constructor accepting its `String` ID nor a default constructor.
 */
private class UncreatableKeeper(
    id: Int
) : ProcessManager<String, Stock, Stock.Builder>(id.toString()) {

    @Assign
    fun handle(command: ReplenishStock): StockReplenished = stockReplenished {
        stock = command.stock
        quantity = command.quantity
    }
}

private class UncreatableKeeperRepo :
    ProcessManagerRepository<String, UncreatableKeeper, Stock>()
