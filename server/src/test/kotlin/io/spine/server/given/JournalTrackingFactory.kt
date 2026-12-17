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
import io.spine.core.Event
import io.spine.core.TenantId
import io.spine.query.RecordQuery
import io.spine.server.ContextSpec
import io.spine.server.entity.Entity
import io.spine.server.storage.DelegatingRecordStorage
import io.spine.server.storage.RecordSpec
import io.spine.server.storage.RecordStorage
import io.spine.server.storage.StorageFactory
import io.spine.server.storage.StorageGroup
import io.spine.server.storage.memory.InMemoryStorageFactory
import io.spine.server.tenant.TenantFunction
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Creates in-memory storages, tracking the event journals it creates.
 *
 * @param undeletable The classes of the entities the journals of which fail
 *   to delete events.
 * @param failingTenant The only tenant for which the deletion fails, or `null` if
 *   it fails always.
 */
internal class JournalTrackingFactory(
    private vararg val undeletable: Class<out Entity<*, *>>,
    private val failingTenant: TenantId? = null
) : StorageFactory {

    private val delegate = InMemoryStorageFactory.newInstance()

    private val journals = CopyOnWriteArraySet<StorageGroup>()

    /**
     * Tells if the factory created a journal of the events of the given entities.
     */
    fun hasJournalOf(entityClass: Class<out Entity<*, *>>): Boolean =
        StorageGroup.of(entityClass) in journals

    override fun <I : Any, R : Message> createRecordStorage(
        context: ContextSpec,
        recordSpec: RecordSpec<I, R>,
        group: StorageGroup?
    ): RecordStorage<I, R> {
        val storage = delegate.createRecordStorage(context, recordSpec, group)
        if (group == null || recordSpec.recordType() != Event::class.java) {
            return storage
        }
        journals.add(group)
        val fails = undeletable.any { StorageGroup.of(it) == group }
        return if (fails) Undeletable(context, storage, group, failingTenant) else storage
    }

    override fun isOpen(): Boolean = delegate.isOpen

    override fun close() = delegate.close()
}

/**
 * A record storage that fails to delete the records matching a query.
 *
 * @param failingTenant The only tenant for which the deletion fails, or `null` if
 *   it fails always.
 */
private class Undeletable<I : Any, R : Message>(
    context: ContextSpec,
    delegate: RecordStorage<I, R>,
    private val group: StorageGroup,
    private val failingTenant: TenantId?
) : DelegatingRecordStorage<I, R>(context, delegate) {

    override fun deleteMatching(query: RecordQuery<I, R>) {
        if (failingTenant == null || failingTenant == currentTenant()) {
            error("Cannot delete from the journal of `${group.name}`.")
        }
        super.deleteMatching(query)
    }

    private fun currentTenant(): TenantId? =
        object : TenantFunction<TenantId>(/* multiTenant = */ true) {
            override fun apply(tenant: TenantId): TenantId = tenant
        }.execute()
}
