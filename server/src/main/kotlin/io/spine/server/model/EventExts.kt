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

@file:Suppress("DEPRECATION") /* We do not want the deprecation warning in Kotlin because of
    our `Nothing` type deprecated in Java. We want deprecation warnings in Kotlin code
    that are caused by deprecations in this file. */

package io.spine.server.model

/**
 * The alias for cases of naming collisions between
 * [io.spine.server.model.Nothing] and [kotlin.Nothing].
 */
@Deprecated(
    message = "Please use `io.spine.server.event.NoReaction` instead",
    replaceWith = ReplaceWith("NoReaction", "io.spine.server.event.NoReaction"),
)
public typealias NoReaction = Nothing
