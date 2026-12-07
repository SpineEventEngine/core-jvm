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

package io.spine.server.model.given.method

/**
 * A class with functions whose names in the bytecode have `$` signs.
 */
@Suppress("FunctionName", "FunctionNaming") // The `$` sign is the point of the test.
internal class DollarSignFunctions {

    /**
     * A function whose name from the source code has a `$` sign.
     */
    fun `on$custom`(value: String): String = value

    /**
     * An `internal` function.
     *
     * In the bytecode, its name is followed by a `$` sign and the name of the module.
     */
    internal fun on(value: String): String = value

    /**
     * An `internal` function whose name from the source code has a `$` sign.
     *
     * In the bytecode, its name is followed by another `$` sign and the name of the module.
     */
    internal fun `on$other`(value: String): String = value
}
