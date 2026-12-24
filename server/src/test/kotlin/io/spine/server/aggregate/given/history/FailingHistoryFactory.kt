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

package io.spine.server.aggregate.given.history

import com.google.protobuf.Message
import io.spine.server.ContextSpec
import io.spine.server.entity.EntityRecord
import io.spine.server.storage.RecordSpec
import io.spine.server.storage.StorageGroup
import io.spine.server.storage.RecordStorage
import io.spine.server.storage.DelegatingRecordStorage
import io.spine.server.storage.RecordWithColumns
import io.spine.server.storage.StorageFactory
import io.spine.server.storage.memory.InMemoryStorageFactory

/**
 * A storage factory whose *state* history storages fail to write.
 *
 * The event journals — and every other storage — work normally, so
 * a dispatch proceeds until the state history append. Serves the spec
 * cases pinning the fail-loud contract of the append: a failure to
 * record the history fails the dispatch.
 */
internal class FailingHistoryFactory : StorageFactory {

    private val delegate = InMemoryStorageFactory.newInstance()

    override fun <I : Any, R : Message> createRecordStorage(
        context: ContextSpec,
        recordSpec: RecordSpec<I, R>,
        group: StorageGroup?
    ): RecordStorage<I, R> {
        val actual = delegate.createRecordStorage(context, recordSpec, group)
        // Fail only the state-history writes: a grouped storage of `EntityRecord`s.
        // The event journal (of `Event`s) and the latest-state storage (belonging
        // to no group) keep working, so a dispatch proceeds until the append.
        return if (group != null && recordSpec.recordType() == EntityRecord::class.java) {
            FailingWrites(context, actual)
        } else {
            actual
        }
    }

    override fun isOpen(): Boolean = delegate.isOpen

    override fun close() = delegate.close()
}

/**
 * A record storage failing each write.
 */
private class FailingWrites<I : Any, R : Message>(
    context: ContextSpec,
    delegate: RecordStorage<I, R>
) : DelegatingRecordStorage<I, R>(context, delegate) {

    override fun write(record: RecordWithColumns<I, R>): Unit =
        error("The history storage always fails to write.")
}
