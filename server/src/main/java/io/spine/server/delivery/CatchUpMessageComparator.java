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

import io.spine.server.delivery.event.CatchUpStarted;
import io.spine.server.event.EventComparator;

import java.io.Serial;
import java.io.Serializable;
import java.util.Comparator;

/**
 * The comparator that sorts the messages chronologically, but ensures that if there is
 * a {@link CatchUpStarted} event in the sorted batch, it goes on top.
 *
 * <p>If there are several such events, they go on top in the chronological order.
 */
final class CatchUpMessageComparator
        implements Comparator<InboxMessage>, Serializable {

    @Serial
    private static final long serialVersionUID = 0L;

    @Override
    public int compare(InboxMessage m1, InboxMessage m2) {
        var firstIsStart = isCatchUpStarted(m1);
        var secondIsStart = isCatchUpStarted(m2);
        if (firstIsStart != secondIsStart) {
            return firstIsStart ? -1 : 1;
        }
        if (m1.hasEvent() && m2.hasEvent()) {
            return EventComparator.chronological()
                                  .compare(m1.getEvent(), m2.getEvent());
        }
        return InboxMessageComparator.chronologically.compare(m1, m2);
    }

    private static boolean isCatchUpStarted(InboxMessage message) {
        return message.hasEvent()
                && message.getEvent()
                          .getMessage()
                          .isSameTypeAs(CatchUpStarted.getDefaultInstance());
    }
}
