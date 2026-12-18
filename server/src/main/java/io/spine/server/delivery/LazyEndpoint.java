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

import io.spine.annotation.Internal;
import io.spine.server.type.SignalEnvelope;

import java.util.function.Function;

/**
 * A lazily initialized {@link io.spine.server.delivery.MessageEndpoint MessageEndpoint},
 * which should be used as a destination for inbox messages.
 *
 * @param <I>
 *         the type of identifier of the endpoint targets
 * @param <M>
 *         the type of the message envelope served by the endpoint
 */
@Internal
@FunctionalInterface
public interface LazyEndpoint<I, M extends SignalEnvelope<?, ?, ?>>
        extends Function<M, MessageEndpoint<I, M>> {
}
