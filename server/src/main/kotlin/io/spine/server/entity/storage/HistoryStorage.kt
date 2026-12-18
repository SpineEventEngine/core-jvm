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

package io.spine.server.entity.storage

import com.google.protobuf.Message
import com.google.protobuf.Timestamp
import io.spine.core.Version
import io.spine.query.RecordQuery
import io.spine.server.ContextSpec
import io.spine.server.storage.MessageStorage
import io.spine.server.storage.StorageFactory

/**
 * An abstract base for the storages of a per-entity history.
 *
 * A history storage keeps items of the type [V] — e.g., the events emitted
 * by an entity, or the records of its past states — appended as the entity
 * handles its signals. Each stored item exposes the three
 * [columns][HistoryColumns], allowing one to manage the history and query it
 * efficiently: the identifier of the entity, the time the item was created,
 * and the number of the entity version the item belongs to.
 *
 * On top of them, the storage provides the [window reads][historyBackward]
 * ordered from newer to older, and the time-based [truncate] maintenance operation.
 *
 * While the reads and the maintenance operations are open to applications,
 * new kinds of histories cannot be defined outside the framework:
 * the constructor is `internal`. Storage vendors customize the persistence
 * via the [RecordStorage][io.spine.server.storage.RecordStorage] delegate
 * their [StorageFactory] creates in
 * [createRecordStorage][io.spine.server.storage.StorageFactory.createRecordStorage].
 *
 * @param I The type of the entity identifiers.
 * @param K The type of the history item identifiers.
 * @param V The type of the stored history items.
 * @param context Specification of the Bounded Context in the scope of which the storage is used.
 * @param spec The specification of the history storage: the record spec persisting
 *   the items (which must list the history columns), the columns to query the history by, and
 *   the storage group telling this history apart from the latest-state storage of the same entity.
 * @param factory The storage factory to use when creating a record storage delegate.
 * @see EntityEventStorage
 * @see EntityStateHistoryStorage
 */
public abstract class HistoryStorage<I : Any, K : Any, V : Message> internal constructor(
    context: ContextSpec,
    spec: HistoryStorageSpec<K, V>,
    factory: StorageFactory
) : MessageStorage<K, V>(
    context,
    factory.createRecordStorage(context, spec.recordSpec, spec.storageGroup)
) {

    /**
     * The columns to manage and query the history by.
     */
    private val column: HistoryColumns<V> = spec.historyColumns

    /**
     * Reads up to [batchSize] most recent history items of the entity with
     * the given identifier, ordered from newer to older.
     *
     * The items are sorted by the entity version and then by the time they
     * were created, both in the descending order.
     *
     * @param entityId The identifier of the entity.
     * @param batchSize The maximum number of the items to read.
     * @param startingFrom If set, only the items with versions lower than this one are read.
     * @return An iterator over the read items.
     * @throws IllegalArgumentException If [batchSize] is not positive, or if the type
     *   of [entityId] is not supported by the framework.
     */
    @JvmOverloads
    public fun historyBackward(
        entityId: I,
        batchSize: Int,
        startingFrom: Version? = null
    ): Iterator<V> {
        require(batchSize > 0) {
            "The batch size must be positive, got $batchSize."
        }
        val idValue = entityIdValueOf(entityId)
        val builder = queryBuilder()
            .where(column.entity_id).isEqualTo(idValue)
        if (startingFrom != null) {
            builder.where(column.version)
                .isLessThan(startingFrom.number)
        }
        val query = builder
            .sortDescendingBy(column.version)
            .sortDescendingBy(column.created)
            .limit(batchSize)
            .build()
        return readAll(query)
    }

    /**
     * Truncates the history, deleting the items created before [olderThan].
     *
     * An item is deleted if and only if it was created strictly before the
     * given time. To purge the whole history, pass the current time — or any
     * moment after the newest item.
     *
     * The items are removed by a query on the [created][HistoryColumns.created]
     * column rather than by reading the history into memory, so the operation
     * scales to large histories.
     *
     * @param olderThan Only the items created strictly before this time are deleted.
     */
    public fun truncate(olderThan: Timestamp) {
        val query = queryBuilder()
            .where(column.created).isLessThan(olderThan)
            .build()
        deleteMatching(query)
    }

    /**
     * Reads all the history items matching the given query.
     *
     * Overrides to expose the method as a part of the public API of this storage.
     */
    public override fun readAll(query: RecordQuery<K, V>): Iterator<V> = super.readAll(query)

    /**
     * Deletes the history item with the given identifier.
     *
     * The history is maintained by the framework write path; this method
     * exists for the maintenance operations, such as the [truncate] trimming.
     *
     * Overrides to expose the method as a part of the public API of this storage.
     *
     * @return `true` if the item was deleted, `false` if it was not found.
     */
    public override fun delete(id: K): Boolean = super.delete(id)

    /**
     * Deletes the history items with the given identifiers.
     *
     * The history is maintained by the framework write path; this method
     * exists for the maintenance operations, such as the [truncate] trimming.
     *
     * Overrides to expose the method as a part of the public API of this storage.
     */
    public override fun deleteAll(ids: Iterable<K>) {
        super.deleteAll(ids)
    }
}
