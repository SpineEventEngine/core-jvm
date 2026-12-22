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

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldContainExactlyInAnyOrder
import io.kotest.matchers.file.shouldNotExist
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import java.io.File
import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import org.gradle.testkit.runner.TaskOutcome.FAILED
import org.gradle.testkit.runner.TaskOutcome.SUCCESS
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

/**
 * Verifies what [PluginPortal] puts ahead of the uploads of a version, in a build with
 * the published modules `lib`, `plugin` and `idle`.
 *
 * `plugin` and `idle` declare a Gradle plugin each, in build scripts of their own,
 * which Gradle evaluates after `spinePublishing` of the root project has run, as it
 * does in the repositories using `config`. The task `publishPlugins` of each stands in
 * for the one of `com.gradle.plugin-publish`, and takes the same `--validate-only`
 * option. The task of `idle` is disabled, the way a module switches off the upload
 * of a snapshot.
 *
 * The destination of the publications answers no request, and no test needs it to:
 * none of them is to reach an upload.
 */
@DisplayName("Ahead of the uploads to the Gradle Plugin Portal, a build should")
internal class PluginPortalIgTest {

    @TempDir
    lateinit var projectDir: File

    @BeforeEach
    fun createBuild() {
        file("settings.gradle.kts").writeText(
            """
            rootProject.name = "portal-sample"
            include("lib", "$plugin", "$idle")
            """.trimIndent()
        )
        file("build.gradle.kts").writeText(rootScript())
        listOf("lib", plugin, idle).forEach { module ->
            file("$module/src/main/java/sample/$module/Stub.java").apply {
                parentFile.mkdirs()
                writeText("package sample.$module;\npublic class Stub {}\n")
            }
        }
        listOf(plugin, idle).forEach { module ->
            file("$module/build.gradle.kts").writeText(pluginScript(module))
        }
    }

    @Test
    fun `fail 'check' for the tags the Portal rejects`() {
        val result = runner(":$plugin:check", "-P$tagsProperty=spine,Gradle,plugin")
            .buildAndFail()

        result.task(":$plugin:${CheckPluginTags.taskName}")?.outcome shouldBe FAILED
        result.output shouldContain "The Gradle Plugin Portal rejects the tags `gradle`, `plugin`"
        result.output shouldContain "`io.spine.sample.$plugin`: `Gradle`, `plugin`."
    }

    @Test
    fun `check the tags of the modules that declare plugins, and only of them`() {
        val result = runner(CheckPluginTags.taskName).build()

        val checks = result.tasks.filter { it.path.endsWith(CheckPluginTags.taskName) }
        checks.map { it.path } shouldContainExactlyInAnyOrder
                listOf(plugin, idle).map { ":$it:${CheckPluginTags.taskName}" }
        checks.forEach { it.outcome shouldBe SUCCESS }
    }

    @Test
    fun `list the enabled uploads`() {
        runner(":${PluginPortalUploads.taskName}").build()

        uploads.readLines() shouldContainExactly listOf(":$plugin:$uploadTask")
    }

    @Test
    fun `list no uploads when no module has the task`() {
        runner(":${PluginPortalUploads.taskName}", "-P$withoutUploads=true").build()

        uploads.readText() shouldBe ""
    }

    /**
     * The `Publish` workflow validates with this very command line, in which the option
     * follows the name selecting the tasks of all projects.
     */
    @Test
    fun `validate with the upload tasks, uploading nothing`() {
        val result = runner(uploadTask, "--validate-only", "--continue").build()

        file(record(plugin)).readText() shouldBe "validated"
        file(record(idle)).shouldNotExist()
        result.executed { "PublicationTo" in it }.shouldBeEmpty()
        // The validation waits for what the uploads wait for.
        result.task(":${PublicationChecksums.aggregatorTaskName}")?.outcome shouldBe SUCCESS
        result.task(":$plugin:${CheckPluginTags.taskName}")?.outcome shouldBe SUCCESS
        result.task(":lib:checkCredentials")?.outcome shouldBe SUCCESS
    }

    private val uploads: File
        get() = file("build/publication/portal-uploads.txt")

    private fun BuildResult.executed(matching: (String) -> Boolean): List<String> =
        tasks.map { it.path }.filter(matching)

    private fun runner(vararg arguments: String): GradleRunner =
        GradleRunner.create()
            .withProjectDir(projectDir)
            .withEnvironment(
                System.getenv() - ciVariables +
                        ("GITHUB_SHA" to "35054d78dfce2a0ead2ca79347ad57f74508977c")
            )
            .withArguments(*arguments, "--stacktrace")

    private fun file(relativePath: String): File = projectDir.resolve(relativePath)

    /**
     * Writes the build script of the root project.
     *
     * The script registers the stand-ins once a module applies `java-gradle-plugin`, as
     * `com.gradle.plugin-publish` registers its task when a module applies that plugin.
     * `dokkaGeneratePublicationJavadoc` stands in for the Dokka task that `javadocJar`
     * of `spinePublishing` depends on.
     */
    private fun rootScript(): String =
        """
        buildscript {
            dependencies {
                classpath(files(
        ${buildSrcClasspath()}
                ))
            }
        }

        import io.spine.gradle.publish.spinePublishing
        import io.spine.gradle.repo.Credentials
        import io.spine.gradle.repo.Repository
        import org.gradle.api.tasks.options.Option

        abstract class PortalStandIn : DefaultTask() {

            @get:Input
            @get:Optional
            @get:Option(option = "validate-only", description = "Uploads nothing.")
            abstract val validateOnly: Property<Boolean>

            @get:OutputFile
            abstract val record: RegularFileProperty

            @TaskAction
            fun run() {
                val done = if (validateOnly.getOrElse(false)) "validated" else "uploaded"
                record.get().asFile.writeText(done)
            }
        }

        allprojects {
            group = "io.spine.sample"
            version = "1.0.0"
        }

        subprojects {
            apply(plugin = "java-library")
            apply(plugin = "maven-publish")
            tasks.register("dokkaGeneratePublicationJavadoc")
            val module = name
            if (!rootProject.hasProperty("$withoutUploads")) {
                pluginManager.withPlugin("java-gradle-plugin") {
                    val publishPlugins = tasks.register<PortalStandIn>("$uploadTask") {
                        record.set(rootProject.file("portal-${'$'}module.txt"))
                    }
                    tasks.named("publish") { dependsOn(publishPlugins) }
                }
            }
        }

        spinePublishing {
            modules = setOf("lib", "$plugin", "$idle")
            destinations = setOf(
                Repository(
                    name = "Registry",
                    releases = "$registry",
                    snapshots = "$registry",
                    credentialValues = { Credentials("spine", "secret") }
                )
            )
        }
        """.trimIndent()

    /**
     * Writes the build script of a module declaring a Gradle plugin.
     *
     * The module keeps the publication that `spinePublishing` gives it, rather than
     * the ones `java-gradle-plugin` would add: the publications are not under test.
     *
     * The [idle] module disables its upload here, as a module does for a snapshot:
     * in its own script, which Gradle evaluates after `spinePublishing` of the root
     * project is configured.
     */
    private fun pluginScript(module: String): String =
        """
        plugins {
            `java-gradle-plugin`
        }

        tasks.named { it == "$uploadTask" }.configureEach { enabled = project.name != "$idle" }

        gradlePlugin {
            isAutomatedPublishing = false
            plugins.create("sample") {
                id = "io.spine.sample.$module"
                implementationClass = "sample.$module.Stub"
                tags.set((findProperty("$tagsProperty") as String? ?: "spine,sample").split(","))
            }
        }
        """.trimIndent()

    /**
     * Renders the classpath with the production classes of `buildSrc` as
     * arguments of `files(...)`, for injection into the build script classpath
     * of the generated build.
     *
     * The classpath comes from the `test` task in `buildSrc/build.gradle.kts`.
     */
    private fun buildSrcClasspath(): String {
        val classpath = requireNotNull(System.getProperty("buildSrc.classpath")) {
            "The `buildSrc.classpath` system property is not set." +
                    " It is supplied by the `test` task in `buildSrc/build.gradle.kts`."
        }
        return classpath.split(File.pathSeparator).joinToString(",\n") {
            "        \"${File(it).invariantSeparatorsPath}\""
        }
    }

    private companion object {

        /** The module whose upload to the Portal is enabled. */
        const val plugin = "plugin"

        /** The module whose upload to the Portal is disabled. */
        const val idle = "idle"

        const val uploadTask = PluginPortal.uploadTaskName

        /** The URL of the destination, at which nothing listens. */
        const val registry = "http://127.0.0.1:9/registry"

        /** The project property with the comma-separated tags of the declared plugins. */
        const val tagsProperty = "pluginTags"

        /** The project property that leaves the build without the upload tasks. */
        const val withoutUploads = "withoutUploads"

        /** Obtains the path of the file that the stand-in of the given module writes. */
        fun record(module: String): String = "portal-$module.txt"
    }
}
