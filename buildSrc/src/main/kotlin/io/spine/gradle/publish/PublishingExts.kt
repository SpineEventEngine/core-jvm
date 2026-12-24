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

import htmlDocsJar
import io.spine.gradle.SpineTaskGroup
import io.spine.gradle.isSnapshot
import io.spine.gradle.repo.Repository
import io.spine.gradle.sourceSets
import java.util.*
import java.util.concurrent.Callable
import org.gradle.api.InvalidUserDataException
import org.gradle.api.Project
import org.gradle.api.Task
import org.gradle.api.file.DuplicatesStrategy
import org.gradle.api.publish.PublicationContainer
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.api.publish.maven.tasks.PublishToMavenRepository
import org.gradle.api.tasks.TaskContainer
import org.gradle.api.tasks.TaskProvider
import org.gradle.api.tasks.bundling.Jar
import org.gradle.kotlin.dsl.findByType
import org.gradle.kotlin.dsl.get
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.named
import org.gradle.kotlin.dsl.register
import org.gradle.kotlin.dsl.withType

/**
 * Obtains [PublishingExtension] of this project.
 */
internal val Project.publishingExtension: PublishingExtension
    get() = extensions.getByType()

/**
 * Obtains [PublicationContainer] of this project.
 */
internal val Project.publications: PublicationContainer
    get() = publishingExtension.publications

/**
 * Returns the Maven publications of this project, or an empty collection if
 * the project does not publish.
 */
internal fun Project.mavenPublications(): Collection<MavenPublication> {
    val publishing = extensions.findByType(PublishingExtension::class.java)
        ?: return emptyList()
    return publishing.publications.withType(MavenPublication::class.java)
}

/**
 * Obtains the tasks that are switched off with `enabled = false` among those uploading
 * the given [publication] of this project to Maven repositories.
 *
 * A task switched off with `onlyIf` is not among them, since the condition is not known
 * until the task is about to run.
 *
 * Call this function once the project is evaluated, as its build script may
 * disable the tasks.
 */
internal fun Project.disabledUploads(
    publication: MavenPublication
): List<PublishToMavenRepository> = uploads(publication).filter { !it.enabled }

/**
 * Tells whether the given [publication] of this project has tasks uploading it to Maven
 * repositories, all of them are [disabled][disabledUploads], and the project has no enabled
 * upload to the Gradle Plugin Portal.
 *
 * The Portal gets files of the publications too. Which ones is not checked here, so no
 * publication of a project uploading to the Portal is treated as local-only.
 */
internal fun Project.isLocalOnly(publication: MavenPublication): Boolean {
    val uploads = uploads(publication)
    return uploads.isNotEmpty() &&
            uploads.none { it.enabled } &&
            PluginPortal.enabledUploads(this).isEmpty()
}

private fun Project.uploads(publication: MavenPublication): List<PublishToMavenRepository> =
    tasks.withType<PublishToMavenRepository>().filter { it.publication == publication }

/**
 * Tells whether this publication is the marker of a Gradle plugin, which consists
 * of a POM pointing at the publication of the plugin.
 *
 * Gradle's `java-gradle-plugin` creates a marker for each declared plugin, naming
 * the publication after the plugin with the `PluginMarkerMaven` suffix.
 */
internal val MavenPublication.isPluginMarker: Boolean
    get() = name.endsWith("PluginMarkerMaven")

/**
 * The path to the artifact of this publication in a Maven repository,
 * such as `io/spine/spine-base`.
 */
internal val MavenPublication.repositoryPath: String
    get() = "${groupId.replace('.', '/')}/$artifactId"

/**
 * Obtains the name under which a file of this publication with the given [classifier]
 * and [extension] is published, such as `spine-base-2.0.0-javadoc.jar`.
 *
 * A `null` or empty [classifier] means the file has none, as the POM.
 */
internal fun MavenPublication.publishedName(classifier: String?, extension: String): String {
    val suffix = classifier?.takeIf { it.isNotEmpty() }?.let { "-$it" } ?: ""
    return "$artifactId-$version$suffix.$extension"
}

/**
 * Obtains an instance, if available, of [SpinePublishing] extension
 * applied to this project.
 */
internal val Project.localSpinePublishing: SpinePublishing?
    get() = extensions.findByType<SpinePublishing>()

/**
 * Obtains [SpinePublishing] extension from this [Project].
 *
 * If this [Project] doesn't have one, it returns [SpinePublishing]
 * declared in the root project.
 */
internal val Project.spinePublishing: SpinePublishing
    get() {
        val local = localSpinePublishing
        if (local != null) {
            return local
        }
        val fromRoot = this.rootProject.extensions.findByType<SpinePublishing>()
        if (fromRoot != null) {
            return fromRoot
        }
        error("`SpinePublishing` is not found in `${project.name}`.")
    }

/**
 * Tells if this project has custom publishing.
 *
 * For a multi-module project this is checked by presence of this project
 * in the list of [SpinePublishing.modulesWithCustomPublishing] of the root project.
 *
 * In a single-module project, the value of the [SpinePublishing.customPublishing]
 * property is returned.
 */
internal val Project.hasCustomPublishing: Boolean
    get() = rootProject.spinePublishing.modulesWithCustomPublishing.contains(name)
            || spinePublishing.customPublishing

private const val PUBLISH_TASK = "publish"

/**
 * Locates `publish` task in this [TaskContainer].
 *
 * This task publishes all defined publications to all defined repositories. To achieve that,
 * the task depends on all `publish`*PubName*`PublicationTo`*RepoName*`Repository` tasks.
 *
 * Please note, task execution would not copy publications to the local Maven cache.
 *
 * @see <a href="https://docs.gradle.org/current/userguide/publishing_maven.html#publishing_maven:tasks">
 *     Tasks | The Maven Publish Plugin</a>
 */
internal val TaskContainer.publish: TaskProvider<Task>
    get() = named(PUBLISH_TASK)

/**
 * Sets dependencies for `publish` task in this [Project].
 *
 * This method performs the following:
 *
 *  1. When this [Project] is not a root, makes `publish` task in a root project
 *     depend on a local `publish`.
 *  2. Makes the local `publish` task verify that credentials are present for each
 *     of the destination repositories.
 *  3. Makes each upload of this [Project] [wait][requireBeforeUploads] for this check in
 *     the whole build. Otherwise, a build running with `--continue` would upload to
 *     the repositories that have the credentials, leaving the version published in part.
 */
internal fun Project.configurePublishTask(destinations: Set<Repository>) {
    attachCredentialsVerification(destinations)
    bindToRootPublish()
}

private fun Project.attachCredentialsVerification(destinations: Set<Repository>) {
    val checkCredentials = tasks.registerCheckCredentialsTask(destinations)
    val localPublish = tasks.publish
    localPublish.configure { dependsOn(checkCredentials) }
    requireBeforeUploads(checkCredentials.name)
}

/**
 * Makes every task of this project that uploads to a Maven repository, or to the Gradle
 * Plugin Portal, depend on the tasks with the given name in all projects of the build.
 *
 * The scope is the whole build because all its modules are published under one version.
 * A module may configure [SpinePublishing] on its own, and then the root project does
 * not know of it, so depending on the tasks of either of them would not be enough.
 *
 * It is a dependency rather than an ordering, because the distributed workflow
 * publishes with `--continue`. Under this flag, Gradle still runs a task ordered
 * after a failed one, but never a task that depends on it.
 *
 * The task of the Portal depends on them also when it runs with `--validate-only`,
 * uploading nothing: the option is not known until the task runs. So, the validation
 * builds what the uploads wait for (see [PluginPortal]).
 *
 * Publishing to Maven Local is not affected: a local version can be overwritten.
 */
internal fun Project.requireBeforeUploads(taskName: String) {
    // Resolved when Gradle builds the task graph, since the projects configured after
    // this one have not registered their tasks yet.
    val required = Callable {
        rootProject.allprojects.map { project -> project.tasks.named { it == taskName } }
    }
    tasks.withType<PublishToMavenRepository>().configureEach { dependsOn(required) }
    tasks.named { it == PluginPortal.uploadTaskName }.configureEach { dependsOn(required) }
}

private fun Project.bindToRootPublish() {
    if (project == rootProject) {
        return
    }

    val localPublish = tasks.publish
    val rootPublish = rootProject.tasks.getOrCreatePublishTask()
    rootPublish.configure { dependsOn(localPublish) }
}

/**
 * Use this task accessor when it is not guaranteed that the task is present
 * in this [TaskContainer].
 */
private fun TaskContainer.getOrCreatePublishTask(): TaskProvider<Task> =
    if (names.contains(PUBLISH_TASK)) {
        named(PUBLISH_TASK)
    } else {
        register(PUBLISH_TASK) {
            group = SpineTaskGroup.name
            description = "Aggregates `publish` tasks of all subprojects"
        }
    }

@Suppress(
    /* Several types of exceptions may be thrown,
       and Kotlin does not have multi-catch support yet. */
    "TooGenericExceptionCaught"
)
private fun TaskContainer.registerCheckCredentialsTask(
    destinations: Set<Repository>,
): TaskProvider<Task> {
    val checkCredentials = "checkCredentials"
    val taskDescription = "Checks credentials for the configured publishing destinations"
    try {
        // The result of this call is ignored intentionally.
        //
        // We expect this line to fail with the exception
        // in case the task with this name is NOT registered.
        //
        // Otherwise, we need to replace the existing task
        // to avoid checking the credentials
        // for some previously asked `destinations`.
        named(checkCredentials)
        val toConfigure = replace(checkCredentials)
        toConfigure.group = SpineTaskGroup.name
        toConfigure.description = taskDescription
        toConfigure.doLastCredentialsCheck(destinations)
        return named(checkCredentials)
    } catch (_: Exception) {
        return register(checkCredentials) {
            group = SpineTaskGroup.name
            description = taskDescription
            doLastCredentialsCheck(destinations)
        }
    }
}

/**
 * Adds an action that fails this task if any of the [destinations] has no credentials.
 *
 * The action obtains the credentials with the [Project] of this task. The project is
 * captured when this function runs, at configuration time, because Gradle deprecates
 * calling [Task.getProject] at execution time. The configuration cache cannot store
 * a project, though, so the task is not compatible with it.
 */
private fun Task.doLastCredentialsCheck(destinations: Set<Repository>) {
    val project = project
    notCompatibleWithConfigurationCache(
        "Obtaining the credentials of a repository requires the `Project`."
    )
    doLast {
        if (logger.isDebugEnabled) {
            val isSnapshot = project.version.toString().isSnapshot()
            val destinationsStr = destinations.joinToString(", ") { it.target(isSnapshot) }
            logger.debug(
                "Project '${project.name}': checking the credentials for repos: $destinationsStr."
            )
        }
        destinations.forEach { it.ensureCredentials(project) }
    }
}

private fun Repository.ensureCredentials(project: Project) {
    val credentials = credentials(project)
    if (Objects.isNull(credentials)) {
        throw InvalidUserDataException(
            "No valid credentials for repository `${this}`. Please make sure " +
                    "to pass username/password or a valid `.properties` file."
        )
    }
}

/**
 * Excludes Google `.proto` sources from all artifacts.
 *
 * Goes through all registered `Jar` tasks and filters out Google's files.
 */
@Suppress("unused")
fun TaskContainer.excludeGoogleProtoFromArtifacts() {
    withType<Jar>().configureEach {
        exclude { it.isGoogleProtoSource() }
    }
}

/**
 * Locates or creates `sourcesJar` task in this [Project].
 *
 * The output of this task is a `jar` archive. The archive contains sources from `main` source set.
 * The task makes sure that sources from the directories below will be included
 * in the resulting archive:
 *
 *  - Kotlin
 *  - Java
 *  - Proto
 *
 * Java and Kotlin sources are default to `main` source set since it is created by `java` plugin.
 * For Proto sources to be included – [special treatment][protoSources] is needed.
 */
fun Project.sourcesJar(): TaskProvider<Jar> = tasks.getOrCreate("sourcesJar") {
    group = SpineTaskGroup.name
    description = "Assembles a JAR with Java, Kotlin, and Proto sources from the `main` source set"
    dependOnGenerateProto()
    archiveClassifier.set("sources")
    // `allSource` also sees the generated `proto-resources` directory, which bundles
    // copies of `.proto` files (this module's own and its dependencies') as runtime resources.
    // This behavior starts from Protobuf Gradle Plugin 0.10.0, and it is not expected
    // to be changed in the future.
    // This is why we do not call `from(protoSources())` in this function any more.
    from(sourceSets["main"].allSource)

    // Even if there are duplicates in sources, we want only one.
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE

    exclude("desc.ref", "*.desc") // Exclude descriptor files and the descriptor reference.
}

/**
 * Locates or creates `protoJar` task in this [Project].
 *
 * The output of this task is a `jar` archive. The archive contains only
 * [Proto sources][protoSources] from `main` source set.
 */
fun Project.protoJar(): TaskProvider<Jar> = tasks.getOrCreate("protoJar") {
    group = SpineTaskGroup.name
    description = "Assembles a JAR with Proto sources from the `main` source set"
    dependOnGenerateProto()
    archiveClassifier.set("proto")
    from(protoSources())
}

/**
 * Locates or creates `testJar` task in this [Project].
 *
 * The output of this task is a `jar` archive. The archive contains compilation output
 * of `test` source set.
 */
internal fun Project.testJar(): TaskProvider<Jar> = tasks.getOrCreate("testJar") {
    group = SpineTaskGroup.name
    description = "Assembles a JAR with compiled output of the `test` source set"
    archiveClassifier.set("test")
    from(sourceSets["test"].output)
}

/**
 * Locates or creates `javadocJar` task in this [Project].
 *
 * The output of this task is a `jar` archive. The archive contains Javadoc,
 * generated upon Java sources from `main` source set. If Javadoc for Kotlin is also needed,
 * apply the Dokka plugin. It tunes `javadoc` task to generate docs upon Kotlin sources as well.
 */
fun Project.javadocJar(): TaskProvider<Jar> = tasks.getOrCreate("javadocJar") {
    group = SpineTaskGroup.name
    description = "Assembles a JAR with generated Javadoc"
    archiveClassifier.set("javadoc")
    val javadocFiles = layout.buildDirectory.dir("dokka/javadoc")
    from(javadocFiles)
    dependsOn("dokkaGeneratePublicationJavadoc")
}

internal fun TaskContainer.getOrCreate(name: String, init: Jar.() -> Unit): TaskProvider<Jar> =
    if (names.contains(name)) {
        named<Jar>(name)
    } else {
        register<Jar>(name) {
            init()
        }
    }

/**
 * Obtains as a set of [Jar] tasks, output of which is used as Maven artifacts.
 *
 * By default, only a jar with Java compilation output is included into publication. This method
 * registers tasks that produce additional artifacts according to the values of [jarFlags].
 *
 * @return the list of the registered tasks.
 */
internal fun Project.artifacts(jarFlags: JarFlags): Set<TaskProvider<Jar>> {
    val tasks = mutableSetOf<TaskProvider<Jar>>()

    if (jarFlags.sourcesJar) {
        tasks.add(sourcesJar())
    }

    tasks.add(javadocJar())
    tasks.add(htmlDocsJar())

    // We don't want to have an empty "proto.jar" when a project doesn't have any Proto files.
    if (hasProto()) {
        tasks.add(protoJar())
    }

    // Here, we don't have the corresponding `hasTests()` check, since this artifact is disabled
    // by default. And turning it on means "We have tests and need them to be published."
    if (jarFlags.publishTestJar) {
        tasks.add(testJar())
    }

    return tasks
}

/**
 * Adds the source code and documentation JARs to the publication.
 */
@Suppress("unused")
fun MavenPublication.addSourceAndDocJars(project: Project) {
    val tasks = mutableSetOf<TaskProvider<Jar>>()
    tasks.add(project.sourcesJar())
    tasks.add(project.javadocJar())
    tasks.add(project.htmlDocsJar())
    if (project.hasProto()) {
        tasks.add(project.protoJar())
    }
    tasks.forEach {
        artifact(it)
    }
}
