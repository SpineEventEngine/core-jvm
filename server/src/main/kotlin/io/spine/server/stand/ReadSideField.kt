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

package io.spine.server.stand

/**
 * The place of a message in the message that holds it.
 *
 * A message packed as `Any` has the place of the `Any` that holds it.
 *
 * Two places are equal if they have the same name, index, and key.
 *
 * @property name The name of the field, as the Protobuf type of the holding message
 *   declares it.
 * @property index The index of the message in the field, if the field is `repeated`;
 *   `null` otherwise.
 * @property key The key of the entry that has the message as its value, if the field is
 *   a `map`; `null` otherwise.
 * @throws IllegalArgumentException If both the index and the key are given.
 */
public data class ReadSideField @JvmOverloads constructor(
    public val name: String,
    public val index: Int? = null,
    public val key: Any? = null
) {

    init {
        require(index == null || key == null) {
            "A field is either `repeated` or a `map`, so a place in the field `$name`" +
                    " cannot have both the index `$index` and the key `$key`."
        }
    }

    /**
     * Obtains the name of the field, followed by the index or the key in square brackets,
     * if the place has one.
     */
    override fun toString(): String = when {
        index != null -> "$name[$index]"
        key != null -> "$name[$key]"
        else -> name
    }
}
