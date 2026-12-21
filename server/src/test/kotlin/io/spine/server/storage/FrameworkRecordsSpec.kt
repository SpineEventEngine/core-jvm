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

package io.spine.server.storage

import com.google.protobuf.Message
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.shouldBe
import io.spine.core.Event
import io.spine.server.ContextSpec
import io.spine.server.aggregate.given.aggregate.TestAggregate
import io.spine.server.delivery.CatchUp
import io.spine.server.delivery.InboxMessage
import io.spine.server.delivery.ShardIndex
import io.spine.server.delivery.ShardSessionRecord
import io.spine.server.storage.memory.InMemoryStorageFactory
import io.spine.server.tenant.DefaultTenantStorage
import io.spine.server.tenant.Tenant
import io.spine.test.aggregate.AggProject
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

/**
 * Guards the list of the framework records against the storages of the framework.
 *
 * Each case creates a storage of the framework through a [StorageFactory], which records
 * the specifications reaching [StorageFactory.createRecordStorage]. A storage library sees
 * the same specifications there. If the framework changes how it specifies the records of
 * a storage, a case here fails until [FrameworkRecords] tells them apart again.
 *
 * A new storage of the framework needs a case here.
 */
@DisplayName("`FrameworkRecords` should")
internal class FrameworkRecordsSpec {

    private val context = ContextSpec.singleTenant("`FrameworkRecords` tests")

    @Nested inner class
    `include the records of` {

        @Test
        fun `the event store`() {
            specsOf { it.createEventStore(context) }.shouldAllBeIncluded()
        }

        @Test
        fun `the event journal of an entity`() {
            specsOf { it.createEntityEventStorage(context, TestAggregate::class.java) }
                .shouldAllBeIncluded()
        }

        @Test
        fun `the state history of an entity`() {
            specsOf { it.createEntityStateHistoryStorage(context, TestAggregate::class.java) }
                .shouldAllBeIncluded()
        }

        @Test
        fun `the inbox`() {
            specsOf { it.createInboxStorage(/* multiTenant = */ false) }.shouldAllBeIncluded()
        }

        @Test
        fun `the catch-up processes`() {
            specsOf { it.createCatchUpStorage(/* multiTenant = */ false) }.shouldAllBeIncluded()
        }

        /**
         * The framework keeps no storage of the sessions: each storage library specifies
         * their records by itself.
         */
        @Test
        fun `the sessions of the delivery shards`() {
            val spec = RecordSpec(
                ShardIndex::class.java,
                ShardSessionRecord::class.java
            ) { it.index }
            FrameworkRecords.includes(spec) shouldBe true
        }
    }

    @Nested inner class
    `not include the records of` {

        @Test
        fun `the entities of an application`() {
            specsOf { it.createEntityRecordStorage(context, TestAggregate::class.java) }
                .shouldNoneBeIncluded()
        }

        @Test
        fun `the tenants, which the framework does not query by their columns`() {
            specsOf { DefaultTenantStorage(it) }.shouldNoneBeIncluded()
        }
    }

    @Nested inner class
    `treat as a framework type` {

        @ParameterizedTest
        @ValueSource(
            classes = [
                Event::class,
                InboxMessage::class,
                CatchUp::class,
                ShardSessionRecord::class,
            ]
        )
        fun `the source type of framework records`(type: Class<out Message>) {
            FrameworkRecords.isFrameworkType(type) shouldBe true
        }
    }

    @Nested inner class
    `not treat as a framework type` {

        /**
         * The state history of an entity is a framework record, but its source type is
         * the class of the entity state, which the latest states of the entity have too.
         */
        @Test
        fun `the state of an entity`() {
            FrameworkRecords.isFrameworkType(AggProject::class.java) shouldBe false
        }

        @Test
        fun `the tenant`() {
            FrameworkRecords.isFrameworkType(Tenant::class.java) shouldBe false
        }
    }
}

/**
 * Returns the specifications of the records for which the given action creates
 * record storages.
 */
private fun specsOf(createStorage: (StorageFactory) -> Unit): List<RecordSpec<*, *>> =
    SpecRecordingFactory().use { factory ->
        createStorage(factory)
        factory.specs
    }

private fun List<RecordSpec<*, *>>.shouldAllBeIncluded() {
    shouldNotBeEmpty()
    filterNot(FrameworkRecords::includes).map(::describe).shouldBeEmpty()
}

private fun List<RecordSpec<*, *>>.shouldNoneBeIncluded() {
    shouldNotBeEmpty()
    filter(FrameworkRecords::includes).map(::describe).shouldBeEmpty()
}

/**
 * Names the source and the identifier types of the given specification.
 *
 * The source type alone does not tell the state history of an entity from its latest states.
 */
private fun describe(spec: RecordSpec<*, *>): String =
    "`${spec.sourceType().simpleName}` by `${spec.idType().simpleName}`"

/**
 * A [StorageFactory] recording the specifications of the records it creates storages for.
 *
 * The in-memory factory creates the storages.
 */
private class SpecRecordingFactory : StorageFactory {

    private val delegate = InMemoryStorageFactory.newInstance()
    private val recorded = mutableListOf<RecordSpec<*, *>>()

    /**
     * The specifications passed to [createRecordStorage], in the order of the calls.
     */
    val specs: List<RecordSpec<*, *>>
        get() = recorded.toList()

    override fun <I : Any, R : Message> createRecordStorage(
        context: ContextSpec,
        recordSpec: RecordSpec<I, R>,
        group: StorageGroup?
    ): RecordStorage<I, R> {
        recorded.add(recordSpec)
        return delegate.createRecordStorage(context, recordSpec, group)
    }

    override fun isOpen(): Boolean = delegate.isOpen

    override fun close() = delegate.close()
}
