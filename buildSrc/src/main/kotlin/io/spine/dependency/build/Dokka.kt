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

package io.spine.dependency.build

// https://github.com/Kotlin/dokka
@Suppress("unused", "ConstPropertyName")
object Dokka {
    private const val group = "org.jetbrains.dokka"

    /**
     * When changing the version, also change the version used in the
     * `buildSrc/build.gradle.kts`.
     *
     * Pinned to `2.2.0`: Dokka `2.3.0` has two regressions for projects that
     * mix Java and Kotlin, [#4618](https://github.com/Kotlin/dokka/issues/4618) and
     * [#4621](https://github.com/Kotlin/dokka/issues/4621). Stay on `2.2.0` until
     * a Dokka release includes both fixes.
     */
    const val version = "2.2.0"

    object GradlePlugin {
        const val id = "org.jetbrains.dokka"

        /**
         * The version of this plugin is already specified in `buildSrc/build.gradle.kts`
         * file. Thus, when applying the plugin to project's build files, only the [id]
         * should be used.
         */
        const val lib = "$group:dokka-gradle-plugin:$version"
    }

    object BasePlugin {
        const val lib = "$group:dokka-base:$version"
    }

    const val analysis = "org.jetbrains.dokka:dokka-analysis:$version"

    object CorePlugin {
        const val lib = "$group:dokka-core:$version"
    }

    /**
     * To generate the documentation as seen from the Java perspective, please use this plugin.
     *
     * @see <a href="https://github.com/Kotlin/dokka#output-formats">
     *     Dokka output formats</a>
     */
    object KotlinAsJavaPlugin {
        const val lib = "$group:kotlin-as-java-plugin:$version"
    }
}
