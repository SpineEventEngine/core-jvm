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

package io.spine.server.entity.given.tryalter

import io.spine.server.command.Assign
import io.spine.server.event.NoReaction
import io.spine.server.event.React
import io.spine.server.procman.ProcessManager
import io.spine.server.procman.ProcessManagerRepository
import io.spine.server.tuple.EitherOf2
import io.spine.test.tryalter.Stock
import io.spine.test.tryalter.command.ReplenishStock
import io.spine.test.tryalter.event.BulkOrderPlaced
import io.spine.test.tryalter.event.StockReplenished
import io.spine.test.tryalter.event.StockReserved
import io.spine.test.tryalter.event.stockReplenished
import io.spine.test.tryalter.event.stockReserved

/**
 * A process manager maintaining a [Stock] — a state with declared constraints:
 * the number of items cannot go negative, and the vendor name is assigned only once.
 *
 * The reaction to [BulkOrderPlaced] guards the constraints preventively with
 * [tryAlter]: an order exceeding the stock is not applied, and no event is emitted.
 */
class StockKeeper(id: String) : ProcessManager<String, Stock, Stock.Builder>(id) {

    @Assign
    internal fun handle(command: ReplenishStock): StockReplenished {
        alter {
            inStock += command.quantity
        }
        return stockReplenished {
            stock = command.stock
            quantity = command.quantity
        }
    }

    @React
    internal fun on(event: BulkOrderPlaced): EitherOf2<StockReserved, NoReaction> {
        val violations = tryAlter {
            inStock -= event.quantity
        }
        return if (violations.isEmpty()) {
            EitherOf2.withA(
                stockReserved {
                    stock = id()
                    quantity = event.quantity
                }
            )
        } else {
            EitherOf2.withB(noReaction())
        }
    }
}

/**
 * The repository of [StockKeeper] process managers.
 */
class StockKeeperRepo : ProcessManagerRepository<String, StockKeeper, Stock>()
