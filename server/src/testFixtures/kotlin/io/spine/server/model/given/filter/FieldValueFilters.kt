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

package io.spine.server.model.given.filter

import io.spine.core.Subscribe
import io.spine.core.Where

/**
 * Declares a subscriber method with a `@Where` filter for each field of [FieldValuesRecorded]
 * and for a field of its nested message.
 *
 * This class is the test environment for `io.spine.server.model.ArgumentFilterSpec`.
 */
@Suppress("UNUSED_PARAMETER") // The methods are only inspected, never called.
class FieldValueFilters {

    @Subscribe
    fun onInt32(@Where(field = "int32_value", equals = "42") e: FieldValuesRecorded) = Unit

    @Subscribe
    fun onInt64(@Where(field = "int64_value", equals = "4200000000") e: FieldValuesRecorded) =
        Unit

    @Subscribe
    fun onUInt32(@Where(field = "uint32_value", equals = "7") e: FieldValuesRecorded) = Unit

    @Subscribe
    fun onBool(@Where(field = "bool_value", equals = "true") e: FieldValuesRecorded) = Unit

    @Subscribe
    fun onFloat(@Where(field = "float_value", equals = "0.5") e: FieldValuesRecorded) = Unit

    @Subscribe
    fun onDouble(@Where(field = "double_value", equals = "0.25") e: FieldValuesRecorded) = Unit

    @Subscribe
    fun onString(@Where(field = "string_value", equals = "foo") e: FieldValuesRecorded) = Unit

    @Subscribe
    fun onEnum(@Where(field = "legume", equals = "PEA") e: FieldValuesRecorded) = Unit

    @Subscribe
    fun onMessage(
        @Where(field = "nested", equals = """{"int32Value": 5}""") e: FieldValuesRecorded
    ) = Unit

    @Subscribe
    fun onNestedInt32(
        @Where(field = "nested.int32_value", equals = "5") e: FieldValuesRecorded
    ) = Unit
}
