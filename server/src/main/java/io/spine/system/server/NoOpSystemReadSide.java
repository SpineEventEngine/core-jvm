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

/**
 * An implementation of {@link SystemReadSide} that never performs an operation.
 *
 * <p>All the methods inherited from {@link SystemReadSide} exit without any action or exception.
 *
 * <p>This implementation is used by the system bounded context itself, since there is no system
 * bounded context for a system bounded context.
 */
public enum NoOpSystemReadSide implements SystemReadSide {

    INSTANCE;

    @Override
    public void register(EventDispatcher dispatcher) {
        // NOP.
    }

    @Override
    public void unregister(EventDispatcher dispatcher) {
        // NOP.
    }
}
