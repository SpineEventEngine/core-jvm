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

package io.spine.server.delivery;

import com.google.protobuf.Timestamp;
import com.google.protobuf.util.Timestamps;
import io.spine.base.Time;

/**
 * The station that removes the delivered messages, unless they are
 * {@linkplain InboxMessage#getKeepUntil() set} to be kept for longer.
 */
final class CleanupStation extends Station {

    private static final DeliveryErrors NO_ERRORS = DeliveryErrors.newBuilder()
                                                                  .build();
    private static final Result NOTHING_DELIVERED = new Result(0, NO_ERRORS);

    /**
     * Looks up through the passed conveyor in order to find the messages that may already be
     * removed.
     *
     * <p>Always reports that no messages were delivered and, therefore, no delivery errors were
     * observed.
     */
    @Override
    public Result process(Conveyor conveyor) {
        for (var message : conveyor) {
            if (message.getStatus() == InboxMessageStatus.DELIVERED) {
                var keepUntil = message.getKeepUntil();
                if (keepUntil.equals(Timestamp.getDefaultInstance()) || isInPast(keepUntil)) {
                    conveyor.remove(message);
                }
            }
        }
        return NOTHING_DELIVERED;
    }

    private static boolean isInPast(Timestamp keepUntil) {
        return Timestamps.compare(Time.currentTime(), keepUntil) > 0;
    }
}
