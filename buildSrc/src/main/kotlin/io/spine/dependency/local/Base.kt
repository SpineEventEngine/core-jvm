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

package io.spine.dependency.local

/**
 * Spine Base module.
 *
 * @see <a href="https://github.com/SpineEventEngine/base-libraries">spine-base-libraries</a>
 */
@Suppress(
    "ConstPropertyName" /* We use a custom convention for artifact properties. */,
    "unused" /* Some subprojects do not use all Base artifacts. */,
)
object Base {
    const val version = "2.0.0-SNAPSHOT.477"
    const val versionForBuildScript = "2.0.0-SNAPSHOT.477"
    const val group = Spine.group
    private const val prefix = "spine"
    const val libModule = "$prefix-base"
    const val lib = "$group:$libModule:$version"
    const val libForBuildScript = "$group:$libModule:$versionForBuildScript"
    const val annotations = "$group:$prefix-annotations:$version"

    /**
     * The same artifact as [annotations], but of [versionForBuildScript].
     *
     * Use this constant to force the version in a `buildscript` block.
     * For the dependencies of a project, use [annotations].
     */
    const val annotationsForBuildScript = "$group:$prefix-annotations:$versionForBuildScript"

    const val environment = "$group:$prefix-environment:$version"
    const val format = "$group:$prefix-format:$version"
}
