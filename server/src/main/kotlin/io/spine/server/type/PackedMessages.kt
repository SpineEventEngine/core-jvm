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

@file:JvmName("PackedMessages")

package io.spine.server.type

import com.google.protobuf.Any
import io.spine.core.typeNameIn
import io.spine.protobuf.AnyPacker.TYPE_URL_PREFIX
import io.spine.protobuf.AnyPacker.TYPE_URL_SEPARATOR
import io.spine.type.KnownTypes
import io.spine.type.TypeName

/**
 * The beginning of the type URLs that `AnyPacker` writes.
 */
private const val STANDARD_START = TYPE_URL_PREFIX + TYPE_URL_SEPARATOR

/**
 * Returns this packed message with the type URL prefix that `AnyPacker` writes.
 *
 * The prefix does not identify the type of the message, but `Any.equals()` compares it.
 * So the same message, packed by a client or stored by an earlier version of the framework,
 * may differ from the one packed here. Convert both before comparing them, or before
 * using them as keys.
 *
 * An `Any` whose type URL has no prefix, or is empty, is returned as is.
 */
internal fun Any.withStandardPrefix(): Any {
    val separator = typeUrl.lastIndexOf(TYPE_URL_SEPARATOR)
    val hasNoPrefix = separator < 0
    val isStandard = separator == TYPE_URL_PREFIX.length && typeUrl.startsWith(TYPE_URL_PREFIX)
    if (hasNoPrefix || isStandard) {
        return this
    }
    val typeName = typeUrl.substring(separator + 1)
    return toBuilder()
        .setTypeUrl(STANDARD_START + typeName)
        .build()
}

/**
 * Obtains the name of the type of this packed message, which a client sent in a request.
 *
 * The prefix of the type URL is ignored, whatever it is. The type may be unknown to
 * the server.
 *
 * Unlike [TypeName.ofEnclosed], this function accepts a value without a slash if it names
 * no known type. So the services tell the client that the type is not supported, as they do
 * for such a value in the target of a query. A known type still needs the slash: without it,
 * the message cannot be unpacked.
 *
 * @throws IllegalArgumentException If the type URL has no type name, or names a known type
 *   without a slash.
 */
internal fun Any.requestedTypeName(): TypeName {
    val name = typeNameIn(typeUrl)
    val isKnown = KnownTypes.instance().contains(name)
    return if (isKnown) TypeName.ofEnclosed(this) else name
}
