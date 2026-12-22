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

import com.sun.net.httpserver.HttpExchange
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.collections.shouldNotBeEmpty
import io.kotest.matchers.file.shouldExist
import io.kotest.matchers.file.shouldNotExist
import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import java.io.File
import org.gradle.testkit.runner.BuildResult
import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

/**
 * Publishes the way the distributed workflow does, with `--continue`, when something
 * goes wrong.
 *
 * The build has the modules `api` and `backend`, listed in `spinePublishing` of the root
 * project, and `solo`, which opens `spinePublishing` on its own, unknown to the root.
 * All are published to two destinations, which the [registry] serves from
 * the [artifactRegistry] and the [gitHub] directories.
 *
 * A published version is immutable, so a version uploaded in part costs a version bump.
 * A problem known before the first upload must therefore leave nothing uploaded, while
 * a failed upload must not stop the others.
 */
@DisplayName("Publication with `--continue` should")
internal class ContinuedPublicationIgTest {

    @TempDir
    lateinit var workDir: File

    private lateinit var registry: RejectingRegistry

    @BeforeEach
    fun createBuild() {
        registry = RejectingRegistry(workDir.resolve("registry"))
        listOf("api", "backend", "solo").forEach { module ->
            source(module).apply {
                parentFile.mkdirs()
                writeText("package sample.$module;\npublic class Stub {}\n")
            }
        }
        project.resolve("settings.gradle.kts").writeText(
            """
            rootProject.name = "continued-sample"
            include("api", "backend", "solo")
            """.trimIndent()
        )
        project.resolve("build.gradle.kts").writeText(buildScript())
        project.resolve("solo/build.gradle.kts").writeText(
            """
            import io.spine.gradle.publish.spinePublishing

            spinePublishing {}
            """.trimIndent()
        )
    }

    @AfterEach
    fun stopRegistry() {
        registry.close()
    }

    @Test
    fun `upload the rest of the version when a repository rejects a file`() {
        registry.rejected = "/$gitHub/$api/$version/$rejectedJar"

        val output = publish().output

        output shouldContain "Received status code 409"
        uploaded("$artifactRegistry/$api") shouldContain rejectedJar
        listOf(backend, solo).forEach {
            uploaded("$artifactRegistry/$it").shouldNotBeEmpty()
            uploaded("$gitHub/$it") shouldContainExactly uploaded("$artifactRegistry/$it")
        }
        project.resolve(portalUpload).shouldExist()
    }

    @Test
    fun `leave the files missing from a repository to be reported`() {
        registry.rejected = "/$gitHub/$api/$version/$rejectedJar"
        publish()

        runner(":${PublicationState.taskName}").buildAndFail()

        val report = project.resolve("build/publication/report.txt").readText()
        val missing = uploaded("$artifactRegistry/$api") - uploaded("$gitHub/$api").toSet()
        missing.shouldNotBeEmpty()
        missing.forEach {
            report shouldContain "`$it` in `${registry.url}/$gitHub`"
        }
        report shouldContain "`$rejectedJar`"
        report shouldNotContain "in `${registry.url}/$artifactRegistry`"
        report shouldNotContain backend
        report shouldContain "Bump the version"
    }

    @ParameterizedTest
    @ValueSource(strings = ["backend", "solo"])
    fun `upload nothing when a module does not build`(module: String) {
        source(module).writeText("This is not Java.")

        val output = publish().output

        output shouldContain "Execution failed for task ':$module:compileJava'"
        uploaded().shouldBeEmpty()
        project.resolve(portalUpload).shouldNotExist()
    }

    @Test
    fun `upload nothing when a destination has no credentials`() {
        val output = publish("-P$withoutCredentials=true").output

        output shouldContain "No valid credentials for repository `GitHub-Packages`"
        uploaded().shouldBeEmpty()
        project.resolve(portalUpload).shouldNotExist()
    }

    @Test
    fun `upload nothing when a plugin has a tag the Gradle Plugin Portal rejects`() {
        val output = publish("-P$pluginTag=gradle").output

        output shouldContain "Execution failed for task ':api:${CheckPluginTags.taskName}'"
        output shouldContain "`io.spine.sample.api`: `gradle`"
        uploaded().shouldBeEmpty()
        project.resolve(portalUpload).shouldNotExist()
    }

    /**
     * Runs the publication, which is expected to fail, as the workflow does.
     */
    private fun publish(vararg arguments: String): BuildResult =
        runner("publish", PublicationChecksums.aggregatorTaskName, "--continue", *arguments)
            .buildAndFail()

    private fun runner(vararg arguments: String): GradleRunner =
        GradleRunner.create()
            .withProjectDir(project)
            .withEnvironment(
                System.getenv() - ciVariables + mapOf(
                    "GITHUB_SHA" to "35054d78dfce2a0ead2ca79347ad57f74508977c",
                    "GITHUB_TOKEN" to "test-token"
                )
            )
            .withArguments(*arguments, "--stacktrace")

    /**
     * Obtains the sorted names of the files uploaded under the given path of the registry,
     * without the checksums and the metadata that accompany them.
     */
    private fun uploaded(path: String = ""): List<String> =
        registry.root.resolve(path).walkTopDown()
            .filter { it.isFile }
            .map { it.name }
            .filterNot { it.startsWith("maven-metadata") }
            .filterNot { it.endsWith(".md5") || it.contains(".sha") }
            .sorted()
            .toList()

    private val project: File
        get() = workDir.resolve("project")

    private fun source(module: String): File =
        project.resolve("$module/src/main/java/sample/$module/Stub.java")

    /**
     * Writes the build script of the fixture.
     *
     * The `publishPlugins` task stands in for the one uploading to the Gradle Plugin
     * Portal, and `dokkaGeneratePublicationJavadoc` for the Dokka one that `javadocJar`
     * of `spinePublishing` depends on.
     *
     * Given the [pluginTag] property, `api` declares a Gradle plugin with that tag.
     * The module keeps the publication that `spinePublishing` gives it, rather than
     * the ones `java-gradle-plugin` would add.
     */
    private fun buildScript(): String =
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

        allprojects {
            group = "io.spine.sample"
            version = "$version"
        }

        subprojects {
            apply(plugin = "java-library")
            apply(plugin = "maven-publish")
            tasks.register("dokkaGeneratePublicationJavadoc")
            the<PublishingExtension>().repositories
                .withType<MavenArtifactRepository>()
                .configureEach { isAllowInsecureProtocol = true }
        }

        project("api") {
            val upload = rootProject.file("$portalUpload")
            val publishPlugins = tasks.register("publishPlugins") {
                doLast { upload.writeText("uploaded") }
            }
            tasks.named("publish") { dependsOn(publishPlugins) }
            findProperty("$pluginTag")?.let { tag ->
                apply(plugin = "java-gradle-plugin")
                configure<GradlePluginDevelopmentExtension> {
                    isAutomatedPublishing = false
                    plugins.create("sample") {
                        id = "io.spine.sample.api"
                        implementationClass = "sample.api.Stub"
                        tags.set(listOf("sample", tag.toString()))
                    }
                }
            }
        }

        fun destination(name: String, path: String, credentials: Credentials?) = Repository(
            name = name,
            releases = "${registry.url}/${'$'}path",
            snapshots = "${registry.url}/${'$'}path",
            credentialValues = { credentials }
        )

        val available = Credentials("spine", "secret")

        spinePublishing {
            modules = setOf("api", "backend")
            destinations = setOf(
                destination(
                    name = "CloudArtifactRegistry",
                    path = "$artifactRegistry",
                    credentials = available
                ),
                destination(
                    name = "GitHub-Packages",
                    path = "$gitHub",
                    credentials = available.takeUnless {
                        project.hasProperty("$withoutCredentials")
                    }
                )
            )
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

        const val version = "1.0.0"
        const val api = "io/spine/sample/spine-api"
        const val backend = "io/spine/sample/spine-backend"
        const val solo = "io/spine/sample/spine-solo"

        /** The paths of the destinations in the registry. */
        const val artifactRegistry = "ar"
        const val gitHub = "github"

        /** The file that a repository rejects. */
        const val rejectedJar = "spine-api-$version-sources.jar"

        /** The file written by the stand-in for an upload to the Gradle Plugin Portal. */
        const val portalUpload = "portal-upload.txt"

        /** The project property that leaves GitHub Packages without credentials. */
        const val withoutCredentials = "withoutCredentials"

        /** The project property with a tag for a Gradle plugin that `api` then declares. */
        const val pluginTag = "pluginTag"
    }
}

/**
 * A loopback Maven registry storing the uploaded files under its [root].
 *
 * Like GitHub Packages with a half-stored file, it answers `409` to an upload
 * of the [rejected] file, and `404` to a request for it.
 */
private class RejectingRegistry(val root: File) : AutoCloseable {

    private val server = loopbackServer()

    /**
     * The path of the URL that does not accept an upload.
     */
    @Volatile
    var rejected: String? = null

    /**
     * The URL of this registry.
     */
    val url: String
        get() = server.url()

    init {
        root.mkdirs()
        server.createContext("/") { exchange -> exchange.use { respond(it) } }
        server.start()
    }

    private fun respond(exchange: HttpExchange) {
        val path = exchange.requestURI.path
        val file = root.resolve(path.removePrefix("/"))
        val content = exchange.requestBody.readBytes()
        when {
            exchange.requestMethod == "PUT" && path == rejected ->
                exchange.sendResponseHeaders(409, -1)
            exchange.requestMethod == "PUT" -> {
                file.parentFile.mkdirs()
                file.writeBytes(content)
                exchange.sendResponseHeaders(201, -1)
            }
            !file.isFile -> exchange.sendResponseHeaders(404, -1)
            exchange.requestMethod == "HEAD" -> exchange.sendResponseHeaders(200, -1)
            else -> {
                val bytes = file.readBytes()
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.write(bytes)
            }
        }
    }

    override fun close() = server.stop(0)
}
