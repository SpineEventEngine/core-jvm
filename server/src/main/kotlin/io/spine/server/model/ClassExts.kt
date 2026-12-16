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

@file:JvmName("Classes")

package io.spine.server.model

/**
 * Obtains the name of this class for diagnostic messages, as the source code refers to it.
 *
 * The names of nested classes are separated with dots, such as `com.acme.Tasks.Process`.
 *
 * A local or an anonymous class, and a class nested in it, cannot be referred to by
 * a qualified name. For such a class, the result is its [binary name][Class.getName].
 */
internal fun Class<*>.sourceName(): String = canonicalName ?: name
