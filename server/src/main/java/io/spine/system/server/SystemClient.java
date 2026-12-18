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

/**
 * The entry point of a system context API exposed to its domain counterpart.
 */
@Internal
public interface SystemClient {

    /**
     * Obtains the system context write side.
     */
    SystemWriteSide writeSide();

    /**
     * Obtains the system context read side.
     */
    SystemReadSide readSide();

    /**
     * Closes the underlying system context.
     */
    void closeSystemContext();
}
