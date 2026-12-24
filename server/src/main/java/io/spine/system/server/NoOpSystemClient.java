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

/**
 * An implementation of {@link SystemClient} that never performs an action.
 *
 * <p>When requested for a read/write side of a system context, always obtains a NOP implementation.
 *
 * <p>An instance of {@code NoOpSystemClient} serves as the system client in the system contexts
 * themselves.
 */
public enum NoOpSystemClient implements SystemClient {

    INSTANCE;

    @Override
    public NoOpSystemWriteSide writeSide() {
        return NoOpSystemWriteSide.INSTANCE;
    }

    @Override
    public NoOpSystemReadSide readSide() {
        return NoOpSystemReadSide.INSTANCE;
    }

    @Override
    public void closeSystemContext() {
        // NOP.
    }
}
