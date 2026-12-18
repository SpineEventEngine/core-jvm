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
import io.spine.dependency.lib.JavaX
import io.spine.dependency.local.Logging
import io.spine.dependency.local.Reflect
import io.spine.dependency.local.Time

plugins {
    module
    id("io.spine.core-jvm")
}

dependencies {
    api(platform(Grpc.bom))
    api(Grpc.core)
    api(Grpc.stub)
    api(Grpc.protobuf)
    api(project(":core"))
    api(Reflect.lib)

    // `@javax.annotation.Generated` is still being used by gRPC.
    api(JavaX.annotations)

    implementation(Grpc.inProcess)
    // This dependency is needed for Logging contexts to work.
    // Since we depend on gRPC, we can use the implementation of the context based on gRPC.
    implementation(Logging.grpcContext)

    testImplementation(Time.testLib)
    testImplementation(project(":client-testlib"))
}

spine {
    coreJvm {
        grpc {
            enabled.set(true)
        }
    }
}
