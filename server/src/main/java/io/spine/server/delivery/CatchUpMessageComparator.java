/*
 * Copyright 2025, TeamDev. All rights reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Redistribution and use in source and/or binary forms, with or without
 * modification, must retain the above copyright notice and the following
 * disclaimer.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS
 * "AS IS" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT
 * LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR
 * A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT
 * OWNER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL,
 * SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT
 * LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE,
 * DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY
 * THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
 * OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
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
