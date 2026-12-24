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

package io.spine.client;

import com.google.common.collect.ImmutableList;
import io.spine.base.EventMessage;

import java.util.ArrayList;
import java.util.List;

/**
 * Collects event types and allows to query them later for the purpose of testing
 * calls made to event consumers.
 */
final class ConsumerCallCounter {

    private final List<Class<? extends EventMessage>> eventTypes = new ArrayList<>();

    void clear() {
        eventTypes.clear();
    }

    void add(EventMessage e) {
        add(e.getClass());
    }

    private void add(Class<? extends EventMessage> eventType) {
        eventTypes.add(eventType);
    }

    boolean contains(Class<? extends EventMessage> type) {
        return eventTypes.contains(type);
    }

    @SafeVarargs
    final boolean containsAll(Class<? extends EventMessage>... types) {
        var asList = ImmutableList.copyOf(types);
        return eventTypes.containsAll(asList);
    }
}
