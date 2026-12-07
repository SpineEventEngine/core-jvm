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

/**
 * The type of objects whose methods receive events without producing events in response.
 *
 * <p>These are the {@linkplain io.spine.core.Subscribe subscribing} methods, and
 * the {@linkplain io.spine.server.command.Command commanding} methods that react to events.
 * The methods that produce events need an {@link io.spine.server.EventProducer EventProducer}
 * instead.
 */
public interface EventReceiver {
}
