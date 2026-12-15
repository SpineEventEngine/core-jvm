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

import com.google.protobuf.Any
import io.spine.base.Identifier
import io.spine.protobuf.AnyPacker
import io.spine.type.toCompactJson

/**
 * Converts this packed entity identifier to the value of
 * the [entity_id][HistoryColumns.entity_id] column.
 *
 * The value is the compact JSON form of the identifier. It does not contain the type URL
 * of the packed identifier, so it does not depend on the prefix of that URL.
 *
 * `Identifier.toString()` is not suitable for this purpose, because it may give the same
 * string for different identifiers. For a message with only one field set, it returns
 * the value of the field, whichever field it is.
 */
internal fun Any.toEntityIdValue(): String = AnyPacker.unpack(this).toCompactJson()

/**
 * Converts the given entity identifier to the value of
 * the [entity_id][HistoryColumns.entity_id] column.
 *
 * @throws IllegalArgumentException If the type of [id] is not supported by the framework.
 */
internal fun <I : kotlin.Any> entityIdValueOf(id: I): String =
    Identifier.pack(id).toEntityIdValue()
