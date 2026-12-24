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

import org.jspecify.annotations.Nullable;
import javax.annotation.concurrent.Immutable;
import java.util.Objects;
import java.util.concurrent.Executor;

import static com.google.common.base.Preconditions.checkNotNull;
import static java.util.Objects.hash;
import static java.util.Objects.nonNull;

/**
 * An immutable set of features of a {@link SystemContext}.
 */
@Immutable
final class SystemConfig implements SystemFeatures {

    private final boolean commandLog;
    private final boolean storeEvents;
    private final @Nullable Executor postingExecutor;

    SystemConfig(boolean commandLog,
                 boolean storeEvents,
                 @Nullable Executor postingExecutor) {
        this.commandLog = commandLog;
        this.storeEvents = storeEvents;
        this.postingExecutor = postingExecutor;
    }

    @Override
    public boolean includeCommandLog() {
        return commandLog;
    }

    @Override
    public boolean includePersistentEvents() {
        return storeEvents;
    }

    @Override
    public boolean postEventsInParallel() {
        return nonNull(postingExecutor);
    }

    /**
     * Returns an {@code Executor} to be used to post system events in parallel.
     *
     * <p>Before calling the method, make sure {@link #postEventsInParallel()} is enabled.
     */
    Executor postingExecutor() {
        checkNotNull(postingExecutor);
        return postingExecutor;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SystemConfig config)) {
            return false;
        }
        return commandLog == config.commandLog &&
                storeEvents == config.storeEvents &&
                Objects.equals(postingExecutor, config.postingExecutor);
    }

    @Override
    public int hashCode() {
        return hash(commandLog, storeEvents);
    }
}
