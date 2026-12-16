/*
 * Copyright 2026, TeamDev. All rights reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Redistribution and use in source and/or binary forms, with or without
 * modification, must retain the above copyright notice and the following
 * disclaimer.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS
 * "AS IS" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT
 * LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR
 * A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT
 * OWNER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL,
 * SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT
 * LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE,
 * DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY
 * THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
 * OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

package io.spine.server.entity.storage

import com.google.protobuf.Any as ProtoAny
import com.google.protobuf.Timestamp
import io.spine.base.Identifier
import io.spine.server.ContextSpec
import io.spine.server.entity.Entity
import io.spine.server.entity.EntityRecord
import io.spine.server.entity.EntityStateKey
import io.spine.server.entity.entityStateKey
import io.spine.server.entity.model.EntityClass
import io.spine.server.storage.RecordSpec
import io.spine.server.storage.StorageFactory
import io.spine.server.storage.StorageGroup
import io.spine.server.type.withStandardPrefix

/**
 * The history of recent states of entities, retained until the application
 * trims it.
 *
 * This [HistoryStorage] stores the [EntityRecord] an entity had after each
 * dispatch, keyed by the entity identifier and the version number. Entities
 * read their recorded states through a
 * [StateHistoryLoader][io.spine.server.entity.StateHistoryLoader]
 * installed by the repository — e.g., `AbstractEntity.stateAt(Timestamp)` — and
 * the storage also serves debugging and analysis, answering
 * the ["state at a time" query][stateAt]. The history is never used for
 * loading: an entity loads from its latest record in the corresponding
 * [EntityRecordStorage].
 *
 * Recording is opt-in per repository and is off by default; see
 * [recordStateHistory][io.spine.server.aggregate.AggregateRepository.recordStateHistory]
 * in `AggregateRepository`. The history is not trimmed automatically:
 * retention is the duty of the application, served by the [trim] and
 * [truncate] maintenance operations.
 *
 * The records are stored as-is; the entity, the time the state became
 * current, and the version number are exposed for querying as the
 * [columns][EntityStateHistoryColumns] derived from the record.
 *
 * Nothing in this storage is specific to a kind of entity; currently,
 * `Aggregate`s are the only kind recording their state history.
 *
 * The storage is identified by the served entity class paired with the
 * type of the stored items, [EntityRecord]: vendors allocate the
 * physical storage by this pair (see
 * [createRecordStorage][io.spine.server.storage.StorageFactory.createRecordStorage]),
 * so a state history stays apart from the histories of other entity
 * classes — even when their identifier values coincide — and from the
 * latest-state records of its own entity class, which never arrive at
 * the history seam.
 *
 * The class is deliberately final: storage vendors customize the persistence
 * via the [RecordStorage][io.spine.server.storage.RecordStorage] delegate
 * created by their [StorageFactory].
 *
 * @param I The type of the identifiers of the entities whose states are recorded.
 * @param context Specification of the Bounded Context in scope of which the storage is used.
 * @param factory The storage factory to use when creating a record storage delegate.
 * @param entityClass The class of the entities whose states are recorded.
 */
public class EntityStateHistoryStorage<I : Any>(
    context: ContextSpec,
    factory: StorageFactory,
    entityClass: Class<out Entity<I, *>>
) : HistoryStorage<I, EntityStateKey, EntityRecord>(
    context,
    HistoryStorageSpec(
        recordSpecFor(entityClass),
        EntityStateHistoryColumns,
        StorageGroup.of(entityClass)
    ),
    factory
) {

    /**
     * Returns the state record the entity had at the given time
     * if the history retains it.
     *
     * The result is the retained record with the most recent timestamp not
     * later than [at]. When several retained records share that instant, the
     * one with the highest version wins.
     *
     * The answer is honest about retention: `null` means the question cannot
     * be answered from the retained window — the time either precedes the
     * oldest retained record, or predates the entity itself.
     *
     * The record is selected by a single query on the
     * [created][EntityStateHistoryColumns.created] column — the newest record
     * of the entity at or before [at] — so the backend returns the answer
     * directly, without reading the history into memory.
     *
     * The records are ordered by [created][EntityStateHistoryColumns.created]
     * before [version][EntityStateHistoryColumns.version]: a backend such as
     * Datastore requires the property under an inequality filter to lead the
     * sort. So the answer is the newest record by creation time — the highest
     * version as long as an entity records its states in the version order,
     * the case for the live per-entity dispatch feeding this history. Should a
     * higher version ever be recorded with an earlier timestamp, the result
     * follows the timestamp rather than the version.
     *
     * @param entityId The identifier of the entity.
     * @param at The point in time to look at.
     * @return The record effective at the given time, or `null` if the history
     *   does not retain it.
     */
    public fun stateAt(entityId: I, at: Timestamp): EntityRecord? {
        val idValue = entityIdValueOf(entityId)
        val query = with(EntityStateHistoryColumns) {
            queryBuilder()
                .where(entity_id).isEqualTo(idValue)
                .where(created).isLessOrEqualTo(at)
                .sortDescendingBy(created)
                .sortDescendingBy(version)
                .limit(1)
                .build()
        }
        return readAll(query).asSequence().firstOrNull()
    }

    /**
     * Stores the given state record in the history.
     *
     * The record is stored as-is, keyed by the entity identifier and the
     * version number. Writing a record with the same entity and version as an
     * already stored record replaces that record instead of duplicating it.
     *
     * @param message The state record to store.
     * @throws IllegalArgumentException If the record has no entity identifier,
     *   no state, no version, or its version has no timestamp.
     */
    public override fun write(message: EntityRecord) {
        validate(message)
        super.write(message)
    }

    /**
     * Stores the given state record under the given identifier.
     *
     * The record key of this storage is derived from the record content,
     * so the passed identifier must match the entity and the version of
     * the record; prefer the one-argument [write].
     *
     * @param id The identifier of the record.
     * @param message The state record to store.
     * @throws IllegalArgumentException If the record is incomplete (see the
     *   one-argument [write]), or if the identifier does not match the record.
     */
    @Synchronized
    public override fun write(id: EntityStateKey, message: EntityRecord) {
        validate(message)
        val expected = message.stateKey()
        val sameEntity = id.entityId.withStandardPrefix() == expected.entityId
        require(sameEntity && id.version == expected.version) {
            "The passed identifier does not match the record. " +
                "Expected entity `${expected.entityId.asIdString()}`" +
                " at version ${expected.version}, " +
                "but got entity `${id.entityId.asIdString()}` at version ${id.version}."
        }
        super.write(expected, message)
    }

    /**
     * Trims the history of the entity with the given identifier, keeping up
     * to [keepMostRecent] most recent records. Passing zero purges the
     * history of the entity.
     *
     * Ranks the records by an identifier-only read: the [record keys][EntityStateKey]
     * of this storage carry the version, so ranking needs no record payloads —
     * trimming reads small identifiers instead of full records with packed states.
     *
     * @param entityId The identifier of the entity.
     * @param keepMostRecent The number of the most recent records to keep.
     * @throws IllegalArgumentException If [keepMostRecent] is negative.
     */
    public fun trim(entityId: I, keepMostRecent: Int) {
        require(keepMostRecent >= 0) {
            "The number of the records to keep must not be negative, got $keepMostRecent."
        }
        val idValue = entityIdValueOf(entityId)
        val selection = queryBuilder()
            .where(EntityStateHistoryColumns.entity_id).isEqualTo(idValue)
            .build()
        val ids = index(selection)
        val toDelete = ids.asSequence()
            .sortedByDescending { it.version }
            .drop(keepMostRecent)
            .toList()
        if (toDelete.isNotEmpty()) {
            deleteAll(toDelete)
        }
    }

    /**
     * Ensures the record carries the fields the history relies upon.
     */
    private fun validate(record: EntityRecord) {
        require(record.hasEntityId()) {
            "The state record must have the entity identifier."
        }
        require(record.hasState()) {
            "The state record must have the entity state."
        }
        require(record.hasVersion()) {
            "The state record must have a version."
        }
        require(record.version.hasTimestamp()) {
            "The version of the state record must have a timestamp."
        }
    }
}

/**
 * Composes a specification on how to store the state records of the entities
 * of the given class.
 *
 * The stored items are [EntityRecord]s wrapping the packed entity state, so
 * the source type of the specification is the class of that state.
 */
private fun recordSpecFor(
    entityClass: Class<out Entity<*, *>>
): RecordSpec<EntityStateKey, EntityRecord> = RecordSpec(
    EntityClass.stateClassOf(entityClass),
    EntityStateKey::class.java,
    EntityRecord::class.java,
    EntityStateHistoryColumns.definitions()
) { record -> record.stateKey() }

/**
 * Composes the history record key of this state record.
 *
 * The packed identifier in the key always has the type URL prefix that `AnyPacker` writes.
 * So a record gets the same key, whichever prefix its own packed identifier has.
 */
private fun EntityRecord.stateKey(): EntityStateKey = entityStateKey {
    entityId = this@stateKey.entityId.withStandardPrefix()
    version = this@stateKey.version.number
}

/**
 * Renders this packed entity identifier as a human-readable string.
 */
private fun ProtoAny.asIdString(): String = Identifier.toString(Identifier.unpack(this))
