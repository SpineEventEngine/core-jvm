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

package io.spine.server.event.model.given.reactor;

import com.google.common.collect.ImmutableSet;
import io.spine.base.EventMessage;
import io.spine.server.event.AbstractEventReactor;
import io.spine.server.event.React;
import io.spine.test.model.ModProjectCreated;
import io.spine.test.model.Rejections;

/**
 * An event reactor that returns a rejection.
 *
 * <p>Such behaviour is not allowed and always leads to an error.
 *
 * <p>If a type-safe return type is used, e.g. a message, an iterable of concrete messages,
 * or a tuple, the error occurs early, when the method is parsed and validated. However, when
 * a non-type-safe type is used, e.g. an iterable of {@link EventMessage}s, the error cannot be
 * detected until the method is invoked and returns a value.
 */
public final class RcReactWithRejection extends AbstractEventReactor {

    @React
    Iterable<EventMessage> on(ModProjectCreated event) {
        return ImmutableSet.of(
                Rejections.ModProjectAlreadyExists
                        .newBuilder()
                        .setId(event.getId())
                        .build()
        );
    }
}
