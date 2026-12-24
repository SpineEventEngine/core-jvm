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

package io.spine.gradle.publish

import io.spine.gradle.SpineTaskGroup
import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction
import org.gradle.language.base.plugins.LifecycleBasePlugin
import org.gradle.plugin.devel.GradlePluginDevelopmentExtension
import org.gradle.work.DisableCachingByDefault

/**
 * Keeps a rejection by the Gradle Plugin Portal ahead of the uploads of a version.
 *
 * The Portal checks the declaration of a plugin on its server, when a version is sent
 * to it. A module switches the upload off for snapshots, which the Portal does
 * not accept. So, the first milestone or release is the first time the Portal sees
 * the declaration. The `Publish` workflow uploads that version to the Maven repositories
 * in the same build, and a version is immutable there. A version that the Portal rejects
 * is then published, but not attested, and no re-run can complete it.
 *
 * Two checks come before the uploads:
 *
 *  1. [CheckPluginTags] fails for the tags the Portal rejects. It needs neither
 *     credentials nor the Portal, so it is a part of `check`, where a pull request
 *     fails for them, and [every upload][requireBeforeUploads] depends on it.
 *  2. The workflow asks the Portal itself, by running the [uploadTaskName] tasks with
 *     their `--validate-only` option in an invocation of its own, before the one that
 *     publishes. [PluginPortalUploads] tells the workflow whether there is anything
 *     to validate. Asked so, the Portal rejects a forbidden tag, and a version of
 *     a plugin that it already has.
 *
 * The second check is not a task of this build because a module has one [uploadTaskName]
 * task, and in one invocation it either validates or uploads. A second task of that type
 * would take the classes of `com.gradle.plugin-publish`. They are not on the classpath
 * of `buildSrc`, and a plugin that is there cannot be requested with a version, as
 * the modules request this one.
 */
internal object PluginPortal {

    /**
     * The name of the task uploading to the Gradle Plugin Portal, registered by
     * the `com.gradle.plugin-publish` plugin.
     */
    const val uploadTaskName = "publishPlugins"

    /**
     * The ID of the Gradle plugin that adds the declarations of plugins to a project.
     * `com.gradle.plugin-publish` applies it.
     */
    private const val pluginDevelopment = "java-gradle-plugin"

    /**
     * Registers [CheckPluginTags] in each of the [published] projects that declare
     * Gradle plugins, and [PluginPortalUploads] in the root project of [host].
     *
     * The uploads of the [published] projects [wait][requireBeforeUploads] for the checks
     * of the whole build, as they do for the credentials.
     *
     * The registration is idempotent, since `spinePublishing { }` may reach a project
     * more than once (see [PublicationChecksums.registerTasks]).
     */
    fun registerTasks(host: Project, published: Set<Project>) {
        published.forEach { project ->
            project.pluginManager.withPlugin(pluginDevelopment) {
                CheckPluginTags.registerIn(project)
            }
            project.requireBeforeUploads(CheckPluginTags.taskName)
        }
        PluginPortalUploads.registerOn(host.rootProject)
    }

    /**
     * Obtains the enabled tasks of the given [project] that upload to the Portal.
     */
    fun enabledUploads(project: Project): List<Task> =
        project.tasks.named { it == uploadTaskName }.filter { it.enabled }
}

/**
 * Fails if a Gradle plugin of the project declares a tag that the Gradle Plugin
 * Portal rejects.
 *
 * The Portal forbids the [tags][forbidden] that would describe every plugin it hosts.
 * The list comes from its response to an upload: "All forbidden tags are: 'gradle',
 * 'plugin'." `com.gradle.plugin-publish` does not check the tags itself.
 *
 * The tags are compared ignoring case. It is not known whether the Portal does so.
 * A tag differing only in case tells as little about a plugin, so nothing is lost
 * by rejecting it here.
 *
 * The task covers every published project that declares Gradle plugins, whether or not
 * it uploads them to the Portal: the tags serve no other purpose.
 */
@DisableCachingByDefault(because = "The task reads a few strings, and writes nothing.")
abstract class CheckPluginTags : DefaultTask() {

    /**
     * The tags of the plugins declared by the project, keyed by the plugin ID.
     */
    @get:Input
    abstract val tags: MapProperty<String, List<String>>

    @TaskAction
    fun check() {
        val rejected = tags.get()
            .mapValues { (_, declared) -> declared.filter { it.lowercase() in forbidden } }
            .filterValues { it.isNotEmpty() }
        if (rejected.isEmpty()) {
            return
        }
        val found = rejected.entries.joinToString(separator = "; ") { (plugin, declared) ->
            "`$plugin`: ${declared.quoted()}"
        }
        throw GradleException(
            "The Gradle Plugin Portal rejects the tags ${forbidden.quoted()}." +
                    " Remove them from the plugins: $found."
        )
    }

    companion object {

        /**
         * The name of the task, registered in a project that declares Gradle plugins.
         */
        const val taskName = "checkPluginTags"

        /**
         * The tags the Portal rejects, in lower case.
         */
        internal val forbidden = setOf("gradle", "plugin")

        /**
         * Registers the task in the given [project], which must have
         * the `java-gradle-plugin` applied, and makes `check` depend on it.
         *
         * Does nothing if the task is registered already.
         */
        internal fun registerIn(project: Project) {
            if (project.tasks.names.contains(taskName)) {
                return
            }
            val declarations =
                project.extensions.getByType(GradlePluginDevelopmentExtension::class.java).plugins
            val task = project.tasks.register(taskName, CheckPluginTags::class.java) {
                group = LifecycleBasePlugin.VERIFICATION_GROUP
                description = "Verifies that the plugins have no tag the Plugin Portal rejects"
                tags.set(project.provider {
                    declarations.associate { (it.id ?: it.name) to it.tags.get().sorted() }
                })
            }
            project.tasks.named { it == "check" }.configureEach { dependsOn(task) }
        }

        private fun Iterable<String>.quoted(): String = joinToString { "`$it`" }
    }
}

/**
 * Lists the tasks of the build that upload to the Gradle Plugin Portal.
 *
 * The `Publish` workflow validates a publication to the Portal by running the tasks
 * named [PluginPortal.uploadTaskName] with the `--validate-only` option. It runs this
 * task first, and validates only if the list is not empty, for two reasons:
 *
 *  - Gradle fails an invocation naming a task that no project has, which is the case
 *    for a build without plugins.
 *  - Gradle skips a disabled task, but not the tasks it depends on. A module disables
 *    the upload of a snapshot, and the validation would build such a version only
 *    to validate nothing.
 *
 * The [listFile] gets the path of each enabled task on a line of its own, and is empty
 * if there is none. A task switched off with `onlyIf` counts as enabled, since
 * the condition is not known until the task is about to run.
 */
@DisableCachingByDefault(because = "Writing the list takes less than storing it.")
abstract class PluginPortalUploads : DefaultTask() {

    /**
     * The paths of the enabled tasks that upload to the Portal.
     */
    @get:Input
    abstract val uploads: ListProperty<String>

    /**
     * The file to write the list to.
     */
    @get:OutputFile
    abstract val listFile: RegularFileProperty

    @TaskAction
    fun write() {
        val paths = uploads.get()
        val file = listFile.get().asFile
        file.parentFile.mkdirs()
        file.writeText(paths.joinToString(separator = "") { "$it\n" })
        if (paths.isEmpty()) {
            logger.lifecycle("No task of this build uploads to the Gradle Plugin Portal.")
        } else {
            logger.lifecycle(
                "Tasks uploading to the Gradle Plugin Portal: ${paths.joinToString()}."
            )
        }
    }

    companion object {

        /**
         * The name of the task, registered in the root project.
         */
        const val taskName = "pluginPortalUploads"

        private const val listFilePath = "publication/portal-uploads.txt"

        /**
         * Registers the task in the given [root] project, unless it is registered already.
         *
         * The uploads are collected once all projects are evaluated, since a module
         * enables or disables its task in its own build script.
         */
        internal fun registerOn(root: Project) {
            if (root.tasks.names.contains(taskName)) {
                return
            }
            val task = root.tasks.register(taskName, PluginPortalUploads::class.java) {
                group = SpineTaskGroup.name
                description = "Lists the tasks that upload to the Gradle Plugin Portal"
                listFile.convention(root.layout.buildDirectory.file(listFilePath))
            }
            root.gradle.projectsEvaluated {
                task.configure {
                    uploads.set(root.allprojects.flatMap { project ->
                        PluginPortal.enabledUploads(project).map { it.path }
                    })
                }
            }
        }
    }
}
