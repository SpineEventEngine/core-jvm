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

package io.spine.system.server;

import io.spine.server.event.EventDispatcher;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * The read side of a system bounded context.
 *
 * <p>A domain context accesses its system counterpart data via a {@code SystemReadSide}.
 */
public interface SystemReadSide {

    /**
     * Registers an event dispatcher for system events.
     *
     * <p>Any system event may be passed to such dispatcher.
     *
     * @param dispatcher
     *         a system event dispatcher
     */
    void register(EventDispatcher dispatcher);

    /**
     * Removes the given system event dispatcher.
     *
     * @param dispatcher
     *         a registered system event dispatcher
     * @see #register(EventDispatcher)
     */
    void unregister(EventDispatcher dispatcher);

    /**
     * Creates a new instance of {@code SystemReadSide} for the given system context.
     *
     * @param context
     *         the system context to fetch data from
     * @return a new instance of {@code SystemReadSide}
     */
    static SystemReadSide newInstance(SystemContext context) {
        checkNotNull(context);
        return new DefaultSystemReadSide(context);
    }
}
