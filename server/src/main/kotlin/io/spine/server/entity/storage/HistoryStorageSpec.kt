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
import io.spine.server.storage.RecordSpec
import io.spine.server.storage.StorageGroup

/**
 * The specification of a [HistoryStorage].
 *
 * Folds into one value the inputs a history storage needs beyond its bounded
 * context and storage factory: the [recordSpec] persisting the history items,
 * the [historyColumns] to manage and query the history by, and the
 * [storageGroup] telling the history apart from the latest-state storage of
 * the same entity.
 *
 * The [recordSpec] must list the [historyColumns] among its columns — build it
 * with [HistoryColumns.definitions] — so that the history can be queried by them.
 *
 * @param K The type of the record identifiers.
 * @param V The type of the stored history items.
 * @property recordSpec The specification of the records persisting the history items.
 * @property historyColumns The columns to manage and query the history by.
 * @property storageGroup The group the record storage of this history belongs to.
 */
internal data class HistoryStorageSpec<K : Any, V : Message>(
    val recordSpec: RecordSpec<K, V>,
    val historyColumns: HistoryColumns<V>,
    val storageGroup: StorageGroup,
)
