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

package io.spine.testing.server;

import com.google.protobuf.Any;
import io.spine.base.EventMessage;
import io.spine.core.Event;
import io.spine.core.Origin;
import io.spine.server.entity.Entity;
import io.spine.server.entity.EntityLifecycle;
import io.spine.system.server.EntityTypeName;
import io.spine.system.server.NoOpSystemWriteSide;
import io.spine.type.TypeName;

import java.util.Optional;

/**
 * A test implementation of {@link EntityLifecycle} that performs no action on any method call.
 */
public final class NoOpLifecycle extends EntityLifecycle {

    private static final NoOpLifecycle INSTANCE = new NoOpLifecycle();

    private NoOpLifecycle() {
        super(NoOpLifecycle.class.getSimpleName(),
              TypeName.of(Any.class),
              NoOpSystemWriteSide.INSTANCE,
              EntityTypeName
                      .newBuilder()
                      .setJavaClassName(Entity.class.getCanonicalName())
                      .build());
    }

    public static NoOpLifecycle instance() {
        return INSTANCE;
    }

    @Override
    protected Optional<Event> postEvent(EventMessage event, Origin explicitOrigin) {
        return Optional.empty();
    }

    @Override
    protected Optional<Event> postEvent(EventMessage event) {
        return Optional.empty();
    }
}
