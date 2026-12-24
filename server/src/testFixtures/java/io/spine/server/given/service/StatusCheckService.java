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

package io.spine.server.given.service;

import com.google.protobuf.Empty;
import io.grpc.stub.StreamObserver;
import io.spine.test.server.Status;
import io.spine.test.server.StatusCheckGrpc;

import static io.spine.base.Time.currentTime;
import static io.spine.test.server.ServerStatus.OK;

public final class StatusCheckService extends StatusCheckGrpc.StatusCheckImplBase {

    @Override
    public void check(Empty request, StreamObserver<Status> responseObserver) {
        Status status = Status.newBuilder()
                .setStatus(OK)
                .setLastUpdated(currentTime())
                .build();
        responseObserver.onNext(status);
        responseObserver.onCompleted();
    }
}
