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

package io.spine.server.event;

import com.google.protobuf.util.Timestamps;
import io.spine.annotation.Internal;
import io.spine.core.Event;
import io.spine.core.EventContext;

import java.io.Serial;
import java.io.Serializable;
import java.util.Comparator;

/**
 * An abstract base for the comparators working with {@link Event}s.
 */
@Internal
public abstract class EventComparator implements Comparator<Event>, Serializable {

    @Serial
    private static final long serialVersionUID = 0L;
    private static final EventComparator chronologically = new Chronological();

    private EventComparator() {
    }

    /**
     * Returns a comparator that compares events by their timestamp in chronological order.
     *
     * <p>In case the timestamps are the same, the {@linkplain EventContext#getVersion()
     * event versions} are compared.
     *
     * <p>If the versions are the same, the values of the {@linkplain Event#getId()
     * event identifiers} are compared lexicographically.
     */
    public static EventComparator chronological() {
        return chronologically;
    }

    /**
     * A comparator that compares events by their timestamp in chronological order.
     *
     * @see #chronological() for a public API
     */
    private static final class Chronological extends EventComparator {

        @Serial
        private static final long serialVersionUID = 0L;

        @Override
        public int compare(Event e1, Event e2) {
            var result = Comparator
                    .comparing(Event::timestamp, Timestamps.comparator())
                    .thenComparing((e) -> e.getContext()
                                           .getVersion()
                                           .getNumber())
                    .thenComparing((e) -> e.getId()
                                           .getValue())
                    .compare(e1, e2);
            return result;
        }
    }
}
