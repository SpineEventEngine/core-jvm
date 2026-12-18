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

import com.google.protobuf.util.Timestamps;
import io.spine.annotation.Internal;

import java.io.Serial;
import java.io.Serializable;
import java.util.Comparator;

/**
 * A comparator comparing the {@link InboxMessage}s so that they appear in a chronological order
 * of their appearance in the corresponding {@code Inbox}.
 *
 * <p>In case the timestamps are equal, the {@linkplain InboxMessage#getVersion() versions}
 * are compared.
 *
 * <p>If the versions are the same too, the messages are compared according to their ID values
 * taken as UUID-strings.
 */
@Internal
public final class InboxMessageComparator implements Comparator<InboxMessage>, Serializable {

    @Serial
    private static final long serialVersionUID = 0L;
    public static final InboxMessageComparator chronologically = new InboxMessageComparator();

    private InboxMessageComparator() {
    }

    @Override
    public int compare(InboxMessage m1, InboxMessage m2) {
        var result = Comparator
                .comparing(InboxMessage::getWhenReceived, Timestamps.comparator())
                .thenComparing(InboxMessage::getVersion)
                .thenComparing((m) -> m.getId()
                                       .getUuid())
                .compare(m1, m2);
        return result;
    }
}
