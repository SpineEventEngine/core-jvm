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

import com.google.protobuf.Timestamp
import com.google.protobuf.util.Durations
import com.google.protobuf.util.Timestamps.add
import com.google.protobuf.util.Timestamps.subtract
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.spine.base.Identifier
import io.spine.base.Time.currentTime
import io.spine.core.Version
import io.spine.core.Versions
import io.spine.protobuf.AnyPacker
import io.spine.server.ContextSpec
import io.spine.server.entity.EntityRecord
import io.spine.server.entity.EntityStateKey
import io.spine.server.entity.copy
import io.spine.server.entity.entityRecord
import io.spine.server.entity.entityStateKey
import io.spine.server.storage.given.EntityRecordStorageTestEnv.TestCounterEntity
import io.spine.server.storage.memory.InMemoryStorageFactory
import io.spine.server.type.given.withEarlierPrefix
import io.spine.server.type.withStandardPrefix
import io.spine.test.storage.StgProject
import io.spine.test.storage.StgProjectId
import io.spine.test.storage.stgProjectId
import io.spine.testdata.Sample
import io.spine.type.fromJson
import io.spine.validation.NonValidated
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("`EntityStateHistoryStorage` should")
internal class EntityStateHistoryStorageSpec {

    private val entityId = stgProjectId { id = "state-tracked-entity" }
    private val anotherEntity = stgProjectId { id = "another-entity" }
    private lateinit var storage: EntityStateHistoryStorage<StgProjectId>
    private var lastVersion = 0

    @BeforeEach
    fun createStorage() {
        val factory = InMemoryStorageFactory.newInstance()
        val context = ContextSpec.singleTenant("`EntityStateHistoryStorage` tests")
        storage = factory.createEntityStateHistoryStorage(context, TestCounterEntity::class.java)
        lastVersion = 0
    }

    @AfterEach
    fun closeStorage() {
        if (::storage.isInitialized && storage.isOpen) {
            storage.close()
        }
    }

    @Test
    fun `provide an empty history for an unknown entity`() {
        val records = storage.historyBackward(entityId, Int.MAX_VALUE)

        records.records().shouldBeEmpty()
    }

    @Test
    fun `reject a non-positive batch size`() {
        shouldThrow<IllegalArgumentException> {
            storage.historyBackward(entityId, batchSize = 0)
        }
        shouldThrow<IllegalArgumentException> {
            storage.historyBackward(entityId, batchSize = -1)
        }
    }

    @Test
    fun `read a key from the JSON form used by the earlier versions`() {
        val storedEarlier = """
            {"entityId": {"@type": "type.spine.io/spine.test.storage.StgProjectId",
                          "id": "${entityId.id}"},
             "version": 7}
            """.trimIndent()

        val key = EntityStateKey::class.java.fromJson(storedEarlier)

        key shouldBe entityStateKey {
            entityId = Identifier.pack(this@EntityStateHistoryStorageSpec.entityId)
                .withEarlierPrefix()
            version = 7
        }
    }

    @Nested inner class
    `store a written record` {

        @Test
        fun `as-is, keyed by its entity and version`() {
            val written = record(number = 1)

            storage.write(written)

            val read = storage.historyBackward(entityId, batchSize = 1).next()
            read shouldBe written
        }

        @Test
        fun `overwriting the record with the same entity and version`() {
            val start = currentTime()
            val first = record(number = 1, at = start)
            val second = record(number = 1, at = add(start, Durations.fromSeconds(10)))

            storage.write(first)
            storage.write(second)

            val read = storage.historyBackward(entityId, Int.MAX_VALUE)
            read.records() shouldContainExactly listOf(second)
        }

        @Test
        fun `under its explicitly given key`() {
            val written = record(number = 1)

            storage.write(idOf(written), written)

            val read = storage.historyBackward(entityId, batchSize = 1).next()
            read shouldBe written
        }

        @Test
        fun `rejecting a record without the entity identifier`() {
            val noEntityId = entityRecord {
                state = packedState()
                version = Versions.newVersion(1, currentTime())
            }
            shouldThrow<IllegalArgumentException> {
                storage.write(noEntityId)
            }
        }

        @Test
        fun `rejecting a record without the entity state`() {
            val stateless = entityRecord {
                entityId = Identifier.pack(this@EntityStateHistoryStorageSpec.entityId)
                version = Versions.newVersion(1, currentTime())
            }
            shouldThrow<IllegalArgumentException> {
                storage.write(stateless)
            }
        }

        @Test
        fun `rejecting a record without a version`() {
            val noVersion = entityRecord {
                entityId = Identifier.pack(this@EntityStateHistoryStorageSpec.entityId)
                state = packedState()
            }
            shouldThrow<IllegalArgumentException> {
                storage.write(noVersion)
            }
        }

        @Test
        fun `rejecting a record whose version has no timestamp`() {
            val timeless = entityRecord {
                entityId = Identifier.pack(this@EntityStateHistoryStorageSpec.entityId)
                state = packedState()
                version = versionWithoutTimestamp()
            }
            shouldThrow<IllegalArgumentException> {
                storage.write(timeless)
            }
        }

        @Test
        fun `rejecting an identifier that does not match the record`() {
            val written = record(number = 1)
            val mismatching = entityStateKey {
                entityId = written.entityId
                version = 42
            }
            shouldThrow<IllegalArgumentException> {
                storage.write(mismatching, written)
            }
        }

        @Test
        fun `rejecting an identifier of another entity`() {
            val written = record(number = 1)
            val ofAnother = idOf(written).copy {
                entityId = Identifier.pack(stgProjectId { id = "another-project" })
            }
            shouldThrow<IllegalArgumentException> {
                storage.write(ofAnother, written)
            }
        }

        @Test
        fun `rejecting an identifier without the entity`() {
            val written = record(number = 1)
            val noEntity = entityStateKey { version = 1 }

            val exception = shouldThrow<IllegalArgumentException> {
                storage.write(noEntity, written)
            }

            exception.message shouldContain "does not match the record"
        }

        private fun versionWithoutTimestamp(): @NonValidated Version =
            Version.newBuilder()
                .setNumber(1)
                .buildPartial()
    }

    @Nested inner class
    `read the state history` {

        @Test
        fun `newest first`() {
            val written = appendRecords(count = 5)

            val read = storage.historyBackward(entityId, Int.MAX_VALUE)

            read.records() shouldContainExactly written.reversed()
        }

        @Test
        fun `ordered by the version even when the timestamps disagree`() {
            val now = currentTime()
            // A lower version stamped *later* than a higher one: the sort
            // must rank by the version, not by the time.
            val first = writeRecord(number = 1, at = add(now, Durations.fromSeconds(100)))
            val second = writeRecord(number = 2, at = now)

            val read = storage.historyBackward(entityId, Int.MAX_VALUE)

            read.records() shouldContainExactly listOf(second, first)
        }

        @Test
        fun `limiting the window to the requested batch size`() {
            val written = appendRecords(count = 5)

            val read = storage.historyBackward(entityId, batchSize = 2)

            read.records() shouldContainExactly listOf(written[4], written[3])
        }

        @Test
        fun `only for the entity with the given identifier`() {
            val written = appendRecords(count = 2)
            appendRecords(count = 3, toEntity = anotherEntity)

            val read = storage.historyBackward(entityId, Int.MAX_VALUE)

            read.records() shouldContainExactly written.reversed()
        }

        @Test
        fun `only below the given starting version`() {
            val written = appendRecords(count = 5)
            val versionOfThird = written[2].version

            val read = storage.historyBackward(
                entityId,
                batchSize = Int.MAX_VALUE,
                startingFrom = versionOfThird
            )

            read.records() shouldContainExactly listOf(written[1], written[0])
        }
    }

    @Nested inner class
    `answer the state at a given time` {

        private val start = currentTime()

        @Test
        fun `with the record effective exactly at the given time`() {
            writeRecord(number = 1, at = at(0))
            val second = writeRecord(number = 2, at = at(10))
            writeRecord(number = 3, at = at(20))

            storage.stateAt(entityId, at(10)) shouldBe second
        }

        @Test
        fun `with the latest record effective before the given time`() {
            writeRecord(number = 1, at = at(0))
            val second = writeRecord(number = 2, at = at(10))
            writeRecord(number = 3, at = at(20))

            storage.stateAt(entityId, at(15)) shouldBe second
        }

        @Test
        fun `with the highest version among the records of the same instant`() {
            writeRecord(number = 1, at = at(0))
            writeRecord(number = 2, at = at(10))
            val third = writeRecord(number = 3, at = at(10))

            storage.stateAt(entityId, at(10)) shouldBe third
        }

        @Test
        fun `from a large history`() {
            val written = (1..120).map { n ->
                writeRecord(number = n, at = at(n.toLong()))
            }

            storage.stateAt(entityId, at(3)) shouldBe written[2]
        }

        @Test
        fun `with null when the time precedes the oldest retained record`() {
            // The records of the earlier versions are not retained,
            // as if trimmed away by the depth enforcement.
            writeRecord(number = 3, at = at(20))
            writeRecord(number = 4, at = at(30))

            storage.stateAt(entityId, at(10)) shouldBe null
        }

        @Test
        fun `with null for an unknown entity`() {
            storage.stateAt(entityId, currentTime()) shouldBe null
        }

        private fun at(seconds: Long): Timestamp =
            add(start, Durations.fromSeconds(seconds))
    }

    @Nested inner class
    `trim the per-entity history` {

        @Test
        fun `keeping the requested number of the most recent records`() {
            val written = appendRecords(count = 5)

            storage.trim(entityId, keepMostRecent = 2)

            storage.historyBackward(entityId, Int.MAX_VALUE)
                .records() shouldContainExactly listOf(written[4], written[3])
        }

        @Test
        fun `not touching the records of other entities`() {
            appendRecords(count = 5)
            val theirs = appendRecords(count = 3, toEntity = anotherEntity)

            storage.trim(entityId, keepMostRecent = 2)

            storage.historyBackward(anotherEntity, Int.MAX_VALUE)
                .records() shouldContainExactly theirs.reversed()
        }

        @Test
        fun `doing nothing when the history is within the kept size`() {
            val written = appendRecords(count = 3)

            storage.trim(entityId, keepMostRecent = 10)

            storage.historyBackward(entityId, Int.MAX_VALUE)
                .records() shouldContainExactly written.reversed()
        }

        @Test
        fun `counting the retained records, not the version distance`() {
            val written = appendRecords(count = 6)
            storage.delete(idOf(written[3]))
            storage.delete(idOf(written[4]))

            // Retained: v1, v2, v3, v6. The three most recent of them
            // are v6, v3, v2 — regardless of the version gap.
            storage.trim(entityId, keepMostRecent = 3)

            storage.historyBackward(entityId, Int.MAX_VALUE)
                .records() shouldContainExactly listOf(written[5], written[2], written[1])
        }

        @Test
        fun `purging the whole history of the entity when keeping zero`() {
            appendRecords(count = 3)

            storage.trim(entityId, keepMostRecent = 0)

            storage.historyBackward(entityId, Int.MAX_VALUE)
                .records()
                .shouldBeEmpty()
        }

        @Test
        fun `rejecting a negative window`() {
            shouldThrow<IllegalArgumentException> {
                storage.trim(entityId, keepMostRecent = -1)
            }
        }
    }

    @Nested inner class
    `truncate the history` {

        @Test
        fun `deleting the records older than the given time across all entities`() {
            val longAgo = subtract(currentTime(), Durations.fromDays(365))
            appendRecords(count = 2, at = longAgo)
            appendRecords(count = 2, at = longAgo, toEntity = anotherEntity)
            val ours = appendRecords(count = 2)
            val theirs = appendRecords(count = 2, toEntity = anotherEntity)
            val cutoff = subtract(currentTime(), Durations.fromDays(30))

            storage.truncate(cutoff)

            storage.historyBackward(entityId, Int.MAX_VALUE)
                .records() shouldContainExactly ours.reversed()
            storage.historyBackward(anotherEntity, Int.MAX_VALUE)
                .records() shouldContainExactly theirs.reversed()
        }

        @Test
        fun `purging the whole history, however large, when the cutoff is in the future`() {
            appendRecords(count = 200)
            appendRecords(count = 200, toEntity = anotherEntity)
            val futureCutoff = add(currentTime(), Durations.fromDays(1))

            storage.truncate(futureCutoff)

            storage.historyBackward(entityId, Int.MAX_VALUE)
                .records().shouldBeEmpty()
            storage.historyBackward(anotherEntity, Int.MAX_VALUE)
                .records().shouldBeEmpty()
        }

        @Test
        fun `keeping the whole history when every record is newer than the cutoff`() {
            val written = appendRecords(count = 3)
            val pastCutoff = subtract(currentTime(), Durations.fromDays(365))

            storage.truncate(pastCutoff)

            storage.historyBackward(entityId, Int.MAX_VALUE)
                .records() shouldContainExactly written.reversed()
        }
    }

    @Nested inner class
    `with the records stored with another type URL prefix of the entity ID` {

        private val storedEarlier = record(number = 1).withEarlierId()

        @BeforeEach
        fun storeRecord() {
            storage.write(storedEarlier)
        }

        @Test
        fun `find them in the history`() {
            val read = storage.historyBackward(entityId, Int.MAX_VALUE)

            read.records() shouldContainExactly listOf(storedEarlier)
        }

        @Test
        fun `answer the state at a given time`() {
            storage.stateAt(entityId, currentTime()) shouldBe storedEarlier
        }

        @Test
        fun `trim them`() {
            val recent = record(number = 2)
            storage.write(recent)

            storage.trim(entityId, keepMostRecent = 1)

            val read = storage.historyBackward(entityId, Int.MAX_VALUE)
            read.records() shouldContainExactly listOf(recent)
            val stillStored = storage.delete(idOf(storedEarlier))
            stillStored shouldBe false
        }

        @Test
        fun `overwrite the record of the same entity and version`() {
            val rewritten = record(number = 1)

            storage.write(rewritten)

            val read = storage.historyBackward(entityId, Int.MAX_VALUE)
            read.records() shouldContainExactly listOf(rewritten)
        }

        @Test
        fun `accept an explicit key with that prefix, and store it with the standard one`() {
            val rewritten = record(number = 1)
            val earlierKey = entityStateKey {
                entityId = storedEarlier.entityId
                version = 1
            }

            storage.write(earlierKey, rewritten)

            val read = storage.historyBackward(entityId, Int.MAX_VALUE)
            read.records() shouldContainExactly listOf(rewritten)
        }

        private fun EntityRecord.withEarlierId(): EntityRecord =
            copy { entityId = entityId.withEarlierPrefix() }
    }

    @Nested inner class
    `support history maintenance by` {

        @Test
        fun `deleting a record by its identifier`() {
            val written = appendRecords(count = 2)
            val newestId = entityStateKey {
                entityId = Identifier.pack(this@EntityStateHistoryStorageSpec.entityId)
                version = written[1].version.number
            }

            storage.delete(newestId) shouldBe true

            storage.historyBackward(entityId, Int.MAX_VALUE)
                .records() shouldContainExactly listOf(written[0])
            storage.delete(newestId) shouldBe false
        }

        @Test
        fun `deleting several records at once`() {
            val written = appendRecords(count = 3)
            val packedId = Identifier.pack(entityId)
            val ids = written.map {
                entityStateKey {
                    entityId = packedId
                    version = it.version.number
                }
            }

            storage.deleteAll(ids)

            storage.historyBackward(entityId, Int.MAX_VALUE)
                .records()
                .shouldBeEmpty()
        }
    }

    /**
     * Builds a state record of the entity with the given identifier.
     *
     * The state is a randomly populated [StgProject].
     */
    private fun record(
        entity: StgProjectId = entityId,
        number: Int,
        at: Timestamp = currentTime()
    ): EntityRecord = entityRecord {
        entityId = Identifier.pack(entity)
        state = packedState()
        version = Versions.newVersion(number, at)
    }

    /**
     * Builds and stores a state record of the entity with the given identifier.
     */
    private fun writeRecord(
        number: Int,
        at: Timestamp,
        entity: StgProjectId = entityId
    ): EntityRecord {
        val result = record(entity = entity, number = number, at = at)
        storage.write(result)
        return result
    }

    /**
     * Appends the given number of records, with sequentially growing versions,
     * to the history of the entity with the given identifier.
     *
     * The versions continue growing across the calls within one test, so that
     * the batches appended later are the more recent ones.
     *
     * @return The appended records in the order of their versions.
     */
    private fun appendRecords(
        count: Int,
        toEntity: StgProjectId = entityId,
        at: Timestamp? = null
    ): List<EntityRecord> {
        val records = List(count) {
            lastVersion++
            record(entity = toEntity, number = lastVersion, at = at ?: currentTime())
        }
        records.forEach {
            storage.write(it)
        }
        return records
    }

    private fun Iterator<EntityRecord>.records(): List<EntityRecord> =
        asSequence().toList()

    /**
     * Composes the history record key of the given record.
     */
    private fun idOf(record: EntityRecord): EntityStateKey = entityStateKey {
        entityId = record.entityId.withStandardPrefix()
        version = record.version.number
    }

    private companion object {

        /**
         * Packs a randomly populated [StgProject] to serve as a record state.
         */
        private fun packedState(): com.google.protobuf.Any =
            AnyPacker.pack(Sample.messageOfType(StgProject::class.java))
    }
}
