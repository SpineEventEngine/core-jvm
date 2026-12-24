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

package io.spine.server.transport.memory;

import io.spine.base.Identifier;
import io.spine.core.BoundedContextNames;
import io.spine.grpc.MemoizingObserver;
import io.spine.protobuf.AnyPacker;
import io.spine.server.integration.ExternalMessage;
import io.spine.server.transport.ChannelId;
import io.spine.server.transport.memory.given.ThrowingObserver;
import io.spine.server.type.given.GivenEvent;
import io.spine.testing.logging.mute.MuteLogging;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.base.Identifier.newUuid;

@DisplayName("`SingleThreadInMemSubscriber` should")
@SuppressWarnings("deprecation") // Testing the deprecated class.
class SingleThreadInMemSubscriberTest {

    /**
     * Wait time to make sure the observer is called.
     */
    private static final int SYNC_TIMEOUT_MILLS = 500;

    @Test
    @MuteLogging
    @DisplayName("not halt after observer throws an error")
    void recoverFromObserverError() throws InterruptedException {
        var subscriber = new SingleThreadInMemSubscriber(ChannelId.getDefaultInstance());

        var throwingObserver = new ThrowingObserver();
        subscriber.addObserver(throwingObserver);

        var id = Identifier.pack(newUuid());
        var externalMessage = ExternalMessage.newBuilder()
                .setId(id)
                .setOriginalMessage(AnyPacker.pack(GivenEvent.arbitrary()))
                .setBoundedContextName(BoundedContextNames.newName("Orders"))
                .build();
        subscriber.onMessage(externalMessage);

        waitForMessage();

        assertThat(throwingObserver.onNextCalled())
                .isTrue();

        subscriber.removeObserver(throwingObserver);

        var memoizingObserver = new MemoizingObserver<ExternalMessage>();
        subscriber.addObserver(memoizingObserver);
        subscriber.onMessage(externalMessage);

        waitForMessage();

        assertThat(memoizingObserver.firstResponse())
                .isEqualTo(externalMessage);
    }

    private static void waitForMessage() throws InterruptedException {
        Thread.sleep(SYNC_TIMEOUT_MILLS);
    }
}
