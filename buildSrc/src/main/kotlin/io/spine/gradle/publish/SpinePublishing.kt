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

@file:Suppress("TooManyFunctions")

package io.spine.gradle.publish

import io.spine.dependency.local.Spine
import io.spine.gradle.github.pages.PublishAllApiDocs
import io.spine.gradle.repo.Repository
import java.util.Locale
import org.gradle.api.Project
import org.gradle.api.publish.maven.plugins.MavenPublishPlugin
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.create
import org.gradle.kotlin.dsl.findByType

/**
 * Configures [SpinePublishing] extension.
 *
 * This extension sets up publishing of artifacts to Maven repositories.
 *
 * The extension can be configured for single- and multi-module projects.
 *
 * ## Using in a multi-module project
 *
 * When used with a multi-module project, the extension should be opened in a root project's
 * build file. The published modules are specified explicitly by their names:
 *
 * ```kotlin
 * spinePublishing {
 *     modules = setOf(
 *         "subprojectA",
 *         "subprojectB",
 *     )
 *     destinations = PublishingRepos.run { setOf(
 *         cloudArtifactRegistry,
 *         gitHub("<ProjectRepo>")  // The name of the GitHub repository of the project.
 *     )}
 * }
 * ```
 *
 * ### Filtering out test-only modules
 *
 * Sometimes a functional or an integration test requires a significant amount of
 * configuration code that is better understood when isolated into a separate module.
 * Conventionally, we use the `-tests` suffix for naming such modules.
 *
 * In order to avoid publishing of such a test-only module, we use the following extensions
 * for the Gradle [Project] class: [productionModules], [productionModuleNames].
 * So the above code for specifying the modules to publish could be rewritten as follows:
 *
 * ```kotlin
 * spinePublishing {
 *     modules = productionModuleNames.toSet()
 * }
 * ```
 * This code works for most of the projects.
 *
 * ### Arranging custom publishing for a module
 *
 * 1. Modify the list of standardly published modules in the root project like this:
 *
 * ```kotlin
 * spinePublishing {
 *     modules = productionModuleNames
 *       .minus("my-custom-module")
 *       .toSet()
 *
 *     modulesWithCustomPublishing = setOf(
 *         "my-custom-module"
 *     )
 *
 *     // ...
 * }
 * ```
 * 2. Arrange the custom publishing in the `my-custom-module` project.
 *
 * 3. For a publication of a file made with `artifact(...)`, rather than of a software component,
 *    describe what its SBOM lists by calling [sbom] on the publication: the configuration holding
 *    the dependencies its POM declares, and what the artifact bundles.
 *
 * ### Publishing a module to Maven Local only
 *
 * A module needed only by the integration tests of its project is published to Maven Local,
 * but not to remote repositories. Disable the uploads in the build file of such a module:
 *
 * ```kotlin
 * tasks.withType<PublishToMavenRepository>().configureEach {
 *     enabled = false
 * }
 * ```
 *
 * Do not use `onlyIf { false }` for this. The outcome of the condition is not known until
 * a task is about to run, so [PublicationState] would report the module as missing from
 * the repositories, and [PublicationChecksums] would list its files for attestation.
 *
 * ## Using in a single-module project
 *
 * When used with a single-module project, the extension should be opened in a project's build file.
 * Only destinations should be specified:
 *
 * ```kotlin
 * spinePublishing {
 *     destinations = PublishingRepos.run { setOf(
 *         cloudArtifactRegistry,
 *         gitHub("<ProjectRepo>")
 *     )}
 * }
 * ```
 *
 * ## Publishing modules
 *
 * It is worth mentioning that publishing of a module can be configured only from a single place.
 * For example, declaring `subprojectA` as published in a root project and opening
 * `spinePublishing` extension within `subprojectA` itself would lead to an exception.
 *
 * In Gradle, in order to publish something somewhere, one should create a publication. In each
 * of the published modules, the extension will create a [publication][StandardJavaPublicationHandler]
 * named "mavenJava". All artifacts published by this extension belong to this publication.
 *
 * ## Published artifacts
 *
 * By default, along with the compilation output of the `main` source set, the extension publishes
 * the following artifacts:
 *
 * 1. [sourcesJar] — sources from the `main` source set. Includes handcrafted and generated
 *    code in Java, Kotlin, and `.proto` files.
 *
 * 2. [protoJar] – only `.proto` sources from the `main` source set. It is published only if
 *   Proto files are actually present in the source set.
 *
 * 3. [javadocJar] — Javadoc, generated upon Java sources from the `main` source set.
 *   If Javadoc for Kotlin is also needed, apply the Dokka plugin.
 *   It tunes the `javadoc` task to generate docs upon Kotlin sources as well.
 *
 * 4. [htmlDocsJar] — documentation generated by Dokka for Kotlin and Java sources
 *   using the Kotlin API mode.
 *
 * Additionally, [testJar] artifact can be published. This artifact contains compilation output
 * of the `test` source set. Use [SpinePublishing.testJar] to enable its publishing.
 *
 * @see [artifacts]
 * @see SpinePublishing
 */
fun Project.spinePublishing(block: SpinePublishing.() -> Unit): SpinePublishing {
    apply<MavenPublishPlugin>()
    val extension = with(extensions) {
        findByType<SpinePublishing>() ?: create(SpinePublishing.extensionName, project)
    }
    extension.run {
        block()
        configured()
    }
    return extension
}

/**
 * A Gradle extension for setting up publishing of modules of Spine SDK modules
 * using `maven-publish` plugin.
 *
 * ### Implementation Note
 *
 * This extension is overloaded with responsibilities.
 * It basically does what an extension AND a Gradle plugin would normally do.
 *
 * We [should introduce a plugin class](https://github.com/SpineEventEngine/config/issues/562)
 * and move the code related to creating tasks or setting dependencies between them into the plugin.
 *
 * @param project The project in which the extension is opened. By default, this project will be
 *   published as long as a [set][modules] of modules to publish is not specified explicitly.
 *
 * @see spinePublishing
 */
open class SpinePublishing(private val project: Project) {

    companion object {

        /**
         * The default prefix added before a module name when publishing artifacts.
         */
        const val DEFAULT_PREFIX = "spine-"

        /**
         * The reserved value that means that no prefix should be added
         * to a tool module's artifact ID.
         */
        const val NONE_PREFIX = "NONE"

        /**
         * The name of the extension registered in a Gradle project.
         */
        val extensionName: String = SpinePublishing::class.java.simpleName
            .replaceFirstChar { it.lowercase(Locale.ROOT) }
    }

    private val testJar = TestJar()

    /**
     * Set of modules to be published.
     *
     * Both the module's name or path can be used.
     *
     * Use this property if the extension is configured from a root project's build file.
     *
     * If left empty, the [project], in which the extension is opened, will be published.
     *
     * Empty by default.
     */
    var modules: Set<String> = emptySet()

    /**
     * Controls whether the [module][project] needs standard publications.
     *
     * Default value is `false`.
     *
     * In a single module [project], settings this property to `true` it tells
     * that the project configures the publication in a specific way and
     * [CustomPublicationHandler] should be used.
     * Otherwise, the extension will configure the
     * [standard publication][StandardJavaPublicationHandler].
     *
     * This property is an analogue of [modulesWithCustomPublishing] in
     * [multi-module][Project.getSubprojects] projects,
     * for which [spinePublishing] is configured individually.
     *
     * Setting of this property to `true` and having a non-empty [modules] property
     * in the project to which the extension is applied will lead to [IllegalStateException].
     *
     * Settings this property to `true` in a subproject serves only the documentation purposes.
     * This subproject still must be listed in the [modulesWithCustomPublishing] property in
     * the extension of the [rootProject][Project.getRootProject], so that its publication
     * can be configured in a specific way.
     */
    var customPublishing = false

    /**
     * Set of modules that have custom publications and do not need standard ones.
     *
     * Empty by default.
     */
    var modulesWithCustomPublishing: Set<String> = emptySet()

    /**
     * Set of repositories, to which the resulting artifacts will be sent.
     *
     * Usually, Spine-related projects are published to one or more repositories,
     * declared in [PublishingRepos]:
     *
     * ```kotlin
     * destinations = PublishingRepos.run { setOf(
     *      cloudArtifactRegistry,
     *      gitHub("<ProjectRepo>") // The name of the GitHub repository of the project.
     * )}
     * ```
     *
     * If the property is not initialized, the destinations will be taken from
     * the parent project.
     */
    lateinit var destinations: Set<Repository>

    /**
     * A prefix to be added before the name of each artifact, if it does not belong
     * to the Maven group `"io.spine.tools"`.
     *
     * @see toolArtifactPrefix
     */
    var artifactPrefix: String = DEFAULT_PREFIX

    /**
     * A prefix to be added before a module name if it belongs to
     * the Maven group `"io.spine.tools"`.
     *
     * Use `"NONE"` if you need no prefix before tool module names.
     *
     * @see artifactPrefix
     */
    var toolArtifactPrefix: String = ""

    /**
     * Allows enabling publishing of [testJar] artifact, containing compilation output
     * of "test" source set.
     *
     * Here's an example of how to enable it for some of the published modules:
     *
     * ```
     * spinePublishing {
     *     modules = setOf(
     *         "subprojectA",
     *         "subprojectB",
     *     )
     *     testJar {
     *         inclusions = setOf(
     *             "subprojectB",
     *         )
     *     }
     * }
     * ```
     *
     * For all modules, or when the extension is configured within a published module itself:
     *
     * ```
     * spinePublishing {
     *     testJar {
     *         enabled = true
     *     }
     * }
     * ```
     *
     * The resulting artifact is available under the "test" classifier.
     * For example, in Gradle 7+, one could depend on it like this:
     *
     * ```
     * implementation("io.spine:spine-client:$version@test")
     * ```
     */
    fun testJar(block: TestJar.() -> Unit)  = testJar.run(block)

    /**
     * Called to notify the extension that its configuration is completed.
     *
     * On this stage the extension will validate the received configuration and set up
     * `maven-publish` plugin for each published module.
     */
    internal fun configured() {
        ensureTestJarInclusionsArePublished()
        ensureModulesNotDuplicated()
        ensureCustomPublishingNotMisused()

        val projectsToPublish = projectsToPublish()
        projectsToPublish.forEach { project ->
            val jarFlags = JarFlags.create(project.name, testJar)
            project.setUpPublishing(jarFlags)
        }
        PublicationChecksums.registerTasks(project, projectsToPublish)
        PluginPortal.registerTasks(project, projectsToPublish)
        PublicationSbom.registerTasks(project, projectsToPublish)
        // After `PublicationSbom`: its `projectsEvaluated` callback adds the SBOM artifacts
        // that the one of `PublicationState` collects.
        PublicationState.registerOn(project.rootProject)
        // `publishAllApiDocs` is registered here, as this is where the published modules
        // are known. It is not tied to `publish`: neither task depends on the other.
        PublishAllApiDocs.registerIn(project.rootProject, projectsToPublish)
    }

    /**
     * Maps the names of published modules to [Project] instances.
     *
     * The method considers two options:
     *
     * 1. The [set][modules] of subprojects to publish is not empty. It means that the extension
     *   is opened from a root project.
     * 2. The [set][modules] is empty. Then, the [project] in which the extension is opened
     *   will be published.
     *
     * @see modules
     */
    fun projectsToPublish(): Set<Project> {
        if (project.subprojects.isEmpty()) {
            return setOf(project)
        }
        return modules.union(modulesWithCustomPublishing)
            .map { name -> project.project(name) }
            .ifEmpty { setOf(project) }
            .toSet()
    }

    /**
     * Sets up `maven-publish` plugin for the given project.
     *
     * Firstly, an instance of [PublicationHandler] is created for the project depending
     * on the nature of the publication process configured.
     * Then, the handler is scheduled to apply on [Project.afterEvaluate].
     *
     * General rule of thumb is to avoid using [Project.afterEvaluate] of this closure,
     * as it configures a project when its configuration is considered completed.
     * Which is quite counter-intuitive.
     *
     * We selected to use [Project.afterEvaluate] so that we can configure publishing of multiple
     * modules from a root project. When we do this, we configure publishing for a module,
     * a build file of which has not been even evaluated yet.
     *
     * The simplest example here is specifying of `version` and `group` for Maven coordinates.
     * Let's suppose they are declared in a module's build file. It is a common practice.
     * But publishing of the module is configured from a root project's build file.
     * By the time when we need to specify them, we just don't know them.
     * As a result, we have to use [Project.afterEvaluate] in order to guarantee that
     * the module will be configured by the time we configure publishing for it.
     */
    private fun Project.setUpPublishing(jarFlags: JarFlags) {
        val customPublishing = modulesWithCustomPublishing.contains(name) || customPublishing
        val destinations = project.publishTo()
        val handler = if (customPublishing) {
            CustomPublicationHandler.serving(project, destinations)
        } else {
            StandardJavaPublicationHandler.serving(project, destinations, jarFlags)
        }
        afterEvaluate {
            handler.apply()
        }
    }

    /**
     * Obtains the set of repositories for publishing.
     *
     * If there is a local instance of [io.spine.gradle.publish.SpinePublishing] extension,
     * the [destinations] are obtained from this instance.
     * Otherwise, the function attempts to obtain it from a [parent project][Project.getParent].
     * If there is no parent project, an empty set is returned.
     *
     * The normal execution should end up at the root project of a multi-module project
     * if there are no custom destinations specified by the local extension.
     */
    private fun Project.publishTo(): Set<Repository> {
        val ext = localSpinePublishing
        if (ext != null && ext::destinations.isInitialized) {
            return ext.destinations
        }
        return parent?.publishTo() ?: emptySet()
    }

    /**
     * Obtains an artifact ID for the given project.
     *
     * @see artifactPrefix
     * @see toolArtifactPrefix
     */
    fun artifactId(project: Project): String {
        val result = if (project.isTool) {
            check(!toolArtifactPrefix.isEmpty()) {
                "Artifact prefix cannot be empty for tool modules. " +
                        "Please set the `toolArtifactPrefix` property in `spinePublishing`. " +
                        "Use `\"NONE\"` to have an empty prefix for tool modules."
            }
            val prefix =
                if (toolArtifactPrefix == NONE_PREFIX) {
                    ""
                } else {
                    toolArtifactPrefix
                }
            "$prefix${project.name}"
        } else {
            "$artifactPrefix${project.name}"
        }
        return result
    }

    private val Project.isTool: Boolean
        get() = group == Spine.toolsGroup

    /**
     * Ensures that all modules, marked as included into [testJar] publishing,
     * are actually published.
     *
     * It makes no sense to tell a module publish [testJar] artifact, if the module is not
     * published at all.
     */
    private fun ensureTestJarInclusionsArePublished() {
        val nonPublishedInclusions = testJar.inclusions.minus(modules)
        if (nonPublishedInclusions.isNotEmpty()) {
            error(
                "One or more modules are marked as `included into test JAR publication`," +
                        " but they are not even published: $nonPublishedInclusions."
            )
        }
    }

    /**
     * Ensures that publishing of a module is configured only from a single place.
     *
     * We allow configuration of publishing from two places - a root project and the module itself.
     * Here we verify that publishing of a module is not configured in both places simultaneously.
     */
    private fun ensureModulesNotDuplicated() {
        val rootProject = project.rootProject
        if (rootProject == project) {
            return
        }

        val rootExtension = with(rootProject.extensions) { findByType<SpinePublishing>() }
        rootExtension?.let { rootPublishing ->
            val thisProject = setOf(project.name, project.path)
            if (thisProject.minus(rootPublishing.modules).size != 2) {
                error(
                    "Publishing of `$thisProject` module is already configured in a root project!"
                )
            }
        }
    }

    private fun ensureCustomPublishingNotMisused() {
        if (modules.isNotEmpty() && customPublishing) {
            error("`customPublishing` property can be set only if `spinePublishing` extension " +
                    "is open in an individual module, so `modules` property should be empty.")
        }
    }
}
