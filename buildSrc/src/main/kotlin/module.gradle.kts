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

import com.google.protobuf.gradle.GenerateProtoTask
import io.spine.dependency.boms.BomsPlugin
import io.spine.dependency.build.ErrorProne
import io.spine.dependency.kotlinx.AtomicFu
import io.spine.dependency.kotlinx.Coroutines
import io.spine.dependency.lib.Caffeine
import io.spine.dependency.lib.Grpc
import io.spine.dependency.lib.Guava
import io.spine.dependency.lib.Jackson
import io.spine.dependency.lib.JacksonV2
import io.spine.dependency.lib.Kotlin
import io.spine.dependency.lib.KotlinPoet
import io.spine.dependency.lib.Protobuf
import io.spine.dependency.local.Base
import io.spine.dependency.local.BaseTypes
import io.spine.dependency.local.Change
import io.spine.dependency.local.Compiler
import io.spine.dependency.local.CoreJvm
import io.spine.dependency.local.Logging
import io.spine.dependency.local.Reflect
import io.spine.dependency.local.TestLib
import io.spine.dependency.local.Time
import io.spine.dependency.local.ToolBase
import io.spine.dependency.local.Validation
import io.spine.dependency.test.Jacoco
import io.spine.dependency.test.JUnit
import io.spine.gradle.checkstyle.CheckStyleConfig
import io.spine.gradle.github.pages.publishApiDocs
import io.spine.gradle.javac.configureErrorProne
import io.spine.gradle.javac.configureJavac
import io.spine.gradle.javadoc.JavadocConfig
import io.spine.gradle.kotlin.setFreeCompilerArgs
import io.spine.gradle.publish.IncrementGuard
import io.spine.gradle.repo.standardToSpineSdk
import io.spine.gradle.report.license.LicenseReporter
import org.gradle.jvm.tasks.Jar

plugins {
    `java-library`
    id("org.jetbrains.kotlinx.kover")
    id("com.google.protobuf")
    id("net.ltgt.errorprone")
    kotlin("jvm")
    pmd
    `maven-publish`
    id("pmd-settings")
    id("dokka-setup")
    id("module-testing")
    id("detekt-code-analysis")
    idea
}
apply<BomsPlugin>()
apply<IncrementGuard>()

repositories.standardToSpineSdk()

LicenseReporter.generateReportIn(project)
JavadocConfig.applyTo(project)
CheckStyleConfig.applyTo(project)

project.run {
    configureJava(BuildSettings.javaVersion)
    configureKotlin()
    addDependencies()
    forceConfigurations()

    setupPublishing()
    configureTaskDependencies()
    workAroundDescriptorSetCacheBug()
}

kover {
    useJacoco(version = Jacoco.version)
    reports.total.xml.onCheck = true
}

typealias Module = Project

/**
 * TEMPORARY: works around a descriptor-set build-cache correctness bug.
 *
 * `GenerateProtoTask` is a `@CacheableTask` whose build-cache key covers the `.proto`
 * sources and the compiler configuration, but not the descriptor-set file name — and
 * that name embeds the project's Maven version. On a version bump the proto sources are
 * unchanged, so the shared build cache restores a descriptor produced under the previous
 * version's name while the build expects the new one. The mismatch leaves Protobuf types
 * unresolvable at runtime, surfacing as `io.spine.type.UnknownTypeException` in modules
 * unrelated to the change (observed on PR #1645 bumping `.410` -> `.411`).
 *
 * Disabling the build cache for `generateProto` forces a fresh descriptor every build,
 * sidestepping the stale-cache restore. Remove this once the Spine Compiler ships
 * `tool-base` `.403`+ (upstream fix `502e3dfe`), which keys the descriptor-set cache on
 * the file name; the Compiler currently pins `tool-base` `.402`, which predates the fix.
 */
fun Module.workAroundDescriptorSetCacheBug() {
    tasks.withType<GenerateProtoTask>().configureEach {
        outputs.cacheIf { false }
    }
}

/**
 * Configures Java tasks in this project.
 */
fun Module.configureJava(javaVersion: JavaLanguageVersion) {
    java {
        toolchain.languageVersion.set(javaVersion)
    }
    tasks {
        withType<JavaCompile>().configureEach {
            configureJavac()
            configureErrorProne()
        }
        withType<Jar>().configureEach {
            duplicatesStrategy = DuplicatesStrategy.INCLUDE
        }
    }
}

/**
 * Configures Kotlin tasks in this project.
 */
fun Module.configureKotlin() {
    kotlin {
        explicitApi()
        compilerOptions {
            jvmTarget.set(BuildSettings.jvmTarget)
            setFreeCompilerArgs()
        }
    }
}

/**
 * Defines dependencies of this subproject.
 */
fun Module.addDependencies() {
    dependencies {
        ErrorProne.apply {
            errorprone(core)
        }
        implementation(Validation.runtime)
    }
}

/**
 * Forces dependencies of this project.
 */
fun Module.forceConfigurations() {
    configurations {
        forceVersions()
        excludeProtobufLite()

        all {
            exclude(group = "io.spine", module = "spine-flogger-api")
            exclude(group = "io.spine", module = "spine-logging-backend")
            exclude(group = "io.spine", module = "spine-validate")

            resolutionStrategy {
                /* Force the version of gRPC used by the `:client` module over the one
                   set by `mc-java` in the `:core` module when specifying compiler artifact
                   for the gRPC plugin.
                   See `io.spine.tools.mc.java.gradle.plugins.JavaProtocConfigurationPlugin
                   .configureProtocPlugins()` method that sets the version from resources. */
                Grpc.forceArtifacts(project, this@all, this@resolutionStrategy)
                force(Grpc.ProtocPlugin.artifact)

                Jackson.forceArtifacts(project, this@all, this@resolutionStrategy)
                Jackson.DataFormat.forceArtifacts(project, this@all, this@resolutionStrategy)
                Jackson.DataType.forceArtifacts(project, this@all, this@resolutionStrategy)

                JacksonV2.Core.forceArtifacts(project, this@all, this@resolutionStrategy)
                JacksonV2.DataType.forceArtifacts(project, this@all, this@resolutionStrategy)
                JacksonV2.DataFormat.forceArtifacts(project, this@all, this@resolutionStrategy)
                JacksonV2.Module.forceArtifacts(project, this@all, this@resolutionStrategy)
                JacksonV2.Junior.forceArtifacts(project, this@all, this@resolutionStrategy)
                force(
                    // Floor artifacts request the pre-refresh versions;
                    // the Protobuf runtime must never be older than the
                    // refreshed gencode.
                    Coroutines.bom,
                    AtomicFu.lib,
                    Protobuf.javaLib,
                    Caffeine.lib,
                    Base.annotations,
                    Base.environment,
                    Base.format,
                    Base.lib,
                    BaseTypes.lib,
                    Change.lib,
                    Compiler.api,
                    Compiler.backend,
                    Compiler.pluginLib,
                    Compiler.gradleApi,
                    Compiler.params,
                    Compiler.jvm,
                    CoreJvm.server,
                    Grpc.bom,
                    Guava.lib,
                    JUnit.bom,
                    Jackson.annotations,
                    Jackson.bom,
                    JacksonV2.bom,
                    Kotlin.bom,
                    KotlinPoet.lib,
                    Logging.grpcContext,
                    Logging.lib,
                    Logging.libJvm,
                    Reflect.lib,
                    TestLib.lib,
                    Time.lib,
                    Time.javaExtensions,
                    // Gradle treats `2.0.0-SNAPSHOT.x`, which the Compiler plugins request,
                    // as newer than `2.0.0-M1`. Force all the artifacts to avoid the mix.
                    ToolBase.archive,
                    ToolBase.code,
                    ToolBase.fs,
                    ToolBase.gradlePluginApi,
                    ToolBase.intellijPlatform,
                    ToolBase.intellijPlatformJava,
                    ToolBase.javaCode,
                    ToolBase.jvmTools,
                    ToolBase.kotlinCode,
                    ToolBase.pluginBase,
                    ToolBase.protoCode,
                    ToolBase.protobufSetupPlugins,
                    ToolBase.psi,
                    ToolBase.psiJava,
                    ToolBase.rootGradlePlugins,
                    Validation.context,
                    Validation.javaBundle,
                    Validation.gradlePluginLib,
                    Validation.runtime,
                )
            }
        }
    }
}

/**
 * Configures publishing for this subproject.
 */
fun Module.setupPublishing() {
    publishApiDocs {
        rootFolder.set(rootDir)
    }
}
