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

import com.google.errorprone.annotations.Immutable;
import io.spine.base.EventMessage;

/**
 * A marker interface for the signals controlling the execution of catch-up processes.
 */
@Immutable
public interface CatchUpSignal extends EventMessage {

    /**
     * Obtains the identifier of the {@link CatchUp} to which this signal relates.
     */
    CatchUpId getId();
}
