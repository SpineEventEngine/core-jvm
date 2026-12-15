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

@file:JvmName("TypeUrlFields")

package io.spine.core

import io.spine.annotation.Internal
import io.spine.protobuf.AnyPacker.TYPE_URL_SEPARATOR
import io.spine.type.TypeName

/**
 * Obtains the name of the type from the value of a field that identifies a type.
 *
 * The value is either a type name or a type URL. In a URL, the name is the part after
 * the last slash. The prefix before it is ignored.
 *
 * For a packed message, use [TypeName.ofEnclosed].
 *
 * @throws IllegalArgumentException If the value has no type name.
 */
@Internal
public fun typeNameIn(value: String): TypeName {
    val name = withoutUrlPrefix(value)
    require(name.isNotBlank()) { "No type name in the value `$value`." }
    return TypeName.of(name)
}

/**
 * Removes the prefix of the type URL, with the slash after it, from the given value.
 *
 * Unlike [typeNameIn], accepts any string. A value with no slash is returned as is.
 */
@Internal
public fun withoutUrlPrefix(value: String): String =
    value.substringAfterLast(TYPE_URL_SEPARATOR)
