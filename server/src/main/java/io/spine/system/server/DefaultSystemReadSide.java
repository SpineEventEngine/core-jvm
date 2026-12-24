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

import io.spine.annotation.Internal;
import io.spine.server.event.EventBus;
import io.spine.server.event.EventDispatcher;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * The default implementation of a {@link SystemReadSide}.
 *
 * @see SystemReadSide#newInstance(SystemContext)
 */
@Internal
final class DefaultSystemReadSide implements SystemReadSide {

    private final EventBus eventBus;

    DefaultSystemReadSide(SystemContext context) {
        this.eventBus = context.eventBus();
    }

    @Override
    public void register(EventDispatcher dispatcher) {
        checkNotNull(dispatcher);
        eventBus.register(dispatcher);
    }

    @Override
    public void unregister(EventDispatcher dispatcher) {
        checkNotNull(dispatcher);
        eventBus.unregister(dispatcher);
    }
}
