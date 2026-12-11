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

package io.spine.server.given

import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.types.shouldBeInstanceOf
import io.spine.base.EventMessage
import io.spine.logging.Level
import io.spine.testing.server.RecordingLog

/**
 * Obtains the level and the event of the only record of this log, checking that the event
 * is of the type [E].
 */
internal inline fun <reified E : EventMessage> RecordingLog.single(): Pair<Level, E> {
    val records = records
    records shouldHaveSize 1
    val record = records.single()
    return record.level to record.event.shouldBeInstanceOf<E>()
}
