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

package io.spine.testing.server.blackbox.probe;

import io.spine.testing.server.blackbox.BlackBox;

/**
 * Configures the behavior of the {@link BlackBox} on handling runtime exceptions
 * thrown from the handler methods.
 */
enum HandlerFailureTolerance {

    /**
     * Identifies that exceptions must be only logged.
     */
    LOG,

    /**
     * Identifies that exceptions must be raised and tests must be failed.
     */
    RAISE_AND_FAIL
}
