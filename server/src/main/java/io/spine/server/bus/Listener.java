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

package io.spine.server.bus;

import io.spine.server.type.MessageEnvelope;

import java.util.function.Consumer;

/**
 * A listener receives a message when it is posted to a {@code Bus} <em>before</em> it is processed
 * by {@linkplain BusFilter filters}.
 *
 * @param <E>
 *         the type of envelopes of messages posted to the bus
 */
@FunctionalInterface
public interface Listener<E extends MessageEnvelope<?, ?, ?>> extends Consumer<E> {
}
