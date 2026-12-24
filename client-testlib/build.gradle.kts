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

import io.spine.dependency.lib.Grpc
import io.spine.dependency.local.Time

group = "io.spine.tools"

plugins {
    module
    id("io.spine.core-jvm")
}

dependencies {
    api(project(":client"))
    api(project(":core-testlib"))
    api(Time.lib)

    // Gradle would align the gRPC version via the platform `client` declares, but
    // the published POM does not inherit that, so this module imports the BOM itself.
    implementation(platform(Grpc.bom))
    implementation(Grpc.protobuf)
}
