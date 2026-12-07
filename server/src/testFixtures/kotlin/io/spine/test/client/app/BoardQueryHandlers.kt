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

package io.spine.test.client.app

import io.spine.server.query.AppQueryContext
import io.spine.server.query.AppQueryHandler
import io.spine.test.client.board.Card
import io.spine.test.client.users.ActiveUsers

/**
 * Reads the cards that have the status of the query from the Board context, and the number
 * of the active users from the Users context.
 *
 * The cards of the response are sorted by their titles.
 */
class ReadBoardStatsHandler :
    AppQueryHandler<ReadBoardStats.Query, ReadBoardStats.Response>() {

    override fun execute(
        query: ReadBoardStats.Query,
        context: AppQueryContext
    ): ReadBoardStats.Response {
        val withStatus = Card.query()
            .status().`is`(query.status)
            .build()
        val cards = context.run(withStatus)
        return ReadBoardStats.Response.newBuilder()
            .addAllCard(cards.sortedBy { it.title })
            .setActiveUsers(context.countActiveUsers())
            .build()
    }
}

/**
 * Reads the number of the active users from the Users context.
 */
class CountActiveUsersHandler :
    AppQueryHandler<CountActiveUsers.Query, CountActiveUsers.Response>() {

    override fun execute(
        query: CountActiveUsers.Query,
        context: AppQueryContext
    ): CountActiveUsers.Response =
        CountActiveUsers.Response.newBuilder()
            .setCount(context.countActiveUsers())
            .build()
}

/**
 * Reads the number of the active users, which is zero until a user logs in.
 */
private fun AppQueryContext.countActiveUsers(): Long =
    run(ActiveUsers.query().build()).sumOf { it.count }
