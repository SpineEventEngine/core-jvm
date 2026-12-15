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

@file:JvmName("TypeNameExts")

package io.spine.server.type

import io.spine.protobuf.AnyPacker.TYPE_URL_PREFIX
import io.spine.protobuf.AnyPacker.TYPE_URL_SEPARATOR
import io.spine.type.TypeName
import io.spine.type.TypeUrl

/**
 * Converts this name for passing to a function that still accepts a [TypeUrl].
 *
 * The type may be unknown to this server.
 *
 * This is a temporary function. It is to be removed when no function accepts a [TypeUrl].
 */
@Suppress("DEPRECATION") // `TypeUrl` is the parameter type of the functions not migrated yet.
internal fun TypeName.toTypeUrl(): TypeUrl =
    TypeUrl.parse(TYPE_URL_PREFIX + TYPE_URL_SEPARATOR + value())
