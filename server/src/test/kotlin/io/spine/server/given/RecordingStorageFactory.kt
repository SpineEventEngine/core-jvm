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

import com.google.protobuf.Message
import io.spine.core.BoundedContextName
import io.spine.server.ContextSpec
import io.spine.server.storage.RecordSpec
import io.spine.server.storage.RecordStorage
import io.spine.server.storage.StorageFactory
import io.spine.server.storage.StorageGroup
import io.spine.server.storage.memory.InMemoryStorageFactory
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Creates in-memory storages, recording the names of the contexts it creates them for.
 */
internal class RecordingStorageFactory : StorageFactory {

    private val delegate = InMemoryStorageFactory.newInstance()

    private val recorded = CopyOnWriteArraySet<BoundedContextName>()

    /**
     * The names of the contexts for which the factory created storages.
     */
    val contexts: Set<BoundedContextName>
        get() = recorded

    override fun <I : Any, R : Message> createRecordStorage(
        context: ContextSpec,
        recordSpec: RecordSpec<I, R>,
        group: StorageGroup?
    ): RecordStorage<I, R> {
        recorded.add(context.name())
        return delegate.createRecordStorage(context, recordSpec, group)
    }

    override fun isOpen(): Boolean = delegate.isOpen

    override fun close() = delegate.close()
}
