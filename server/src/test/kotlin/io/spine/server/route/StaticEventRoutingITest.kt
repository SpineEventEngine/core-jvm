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

package io.spine.server.route

import io.kotest.matchers.shouldBe
import io.spine.server.given.context.sorting.FigureStats
import io.spine.server.given.context.sorting.FigureStatsView
import io.spine.server.given.context.sorting.Sorter
import io.spine.server.given.context.sorting.SorterKt.bucket
import io.spine.server.given.context.sorting.SorterView
import io.spine.server.given.context.sorting.command.generateFigures
import io.spine.server.given.context.sorting.createSortingContext
import io.spine.testing.server.blackbox.assertEntity
import io.spine.server.given.context.sorting.figure
import io.spine.server.given.context.sorting.sorter
import io.spine.testing.server.blackbox.BlackBox
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("Static event routing should")
internal class StaticEventRoutingITest {

    /**
     * This test verifies that events are routed via static methods defined in
     * [SorterView] and [FigureStatsView] entity classes.
     *
     * The test fires the
     * [io.spine.server.given.context.sorting.command.GenerateFigures] command and then
     * verifies that corresponding views have the expected state, which means that
     * expected events were successfully delivered.
     *
     * @see createSortingContext
     */
    @Test
    fun `route an event via a static method of an entity class`() {
        // The list of figures to generate.
        val figures = listOf(
            figure { circle = true },
            figure { triangle = true },
            figure { square = true }
        )
        // The number of times each figure should be repeated.
        val times = 3

        BlackBox.from(createSortingContext()).use { context ->
            context.receivesCommand(
                generateFigures {
                    figure.addAll(figures)
                    count = times
                }
            )

            // The expected state of the `Sorter` view.
            val expected = sorter {
                id = SorterView.SINGLETON_ID
                val buckets = figures.map { f ->
                    bucket {
                        repeat(times) {
                            figure.add(f)
                        }
                    }
                }
                bucket.addAll(buckets)
            }

            val sorter = context.assertEntity<SorterView, _>(SorterView.SINGLETON_ID)
                .actual()?.state() as Sorter

            sorter.bucketList.toSet() shouldBe expected.bucketList.toSet()

            figures.forEach { figure ->
                // Each `FigureStats` view should contain the expected number.
                val stats = context.assertEntity<FigureStatsView, _>(figure)
                    .actual()?.state() as FigureStats
                stats.count shouldBe times
            }
        }
    }
}
