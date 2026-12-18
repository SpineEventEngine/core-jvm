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

import com.google.errorprone.annotations.CanIgnoreReturnValue;
import io.spine.annotation.Internal;
import io.spine.environment.Environment;
import io.spine.environment.Tests;

import org.jspecify.annotations.Nullable;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.ForkJoinPool;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;
import static java.util.Objects.hash;

/**
 * A configuration of features of a system context.
 *
 * <p>Users may choose to turn certain system features on or off depending
 * on the required performance.
 */
public final class SystemSettings implements SystemFeatures {

    /**
     * A default executor for parallel posting of system events.
     */
    private static final Executor defaultExecutor = ForkJoinPool.commonPool();

    /**
     * A custom executor for parallel posting of system events.
     */
    private @Nullable Executor customExecutor;

    private boolean commandLog;
    private boolean storeEvents;
    private boolean parallelPosting;


    /**
     * Prevents direct instantiation.
     */
    private SystemSettings() {
    }

    /**
     * Obtains the default configuration.
     *
     * <p>By default, the system context:
     * <ol>
     *     <li>Does not store {@link io.spine.system.server.CommandLog CommandLog}.
     *     <li>Does not store system events.
     *     <li>Allows parallel posting of system events in production and disallows in tests.
     * </ol>
     */
    public static SystemSettings defaults() {
        var settings = new SystemSettings()
                .disableCommandLog()
                .forgetEvents();
        if (Environment.instance().is(Tests.class)) {
            settings.disableParallelPosting();
        } else {
            settings.enableParallelPosting();
        }
        return settings;
    }

    /**
     * Enables the configured system context to store
     * {@link io.spine.system.server.CommandLog CommandLog}s for domain commands.
     *
     * @return self for method chaining
     * @see #disableCommandLog()
     */
    @CanIgnoreReturnValue
    public SystemSettings enableCommandLog() {
        this.commandLog = true;
        return this;
    }

    /**
     * Disables {@link io.spine.system.server.CommandLog CommandLog}.
     *
     * <p>This is the default setting.
     *
     * @return self, for method chaining
     * @see #enableCommandLog()
     */
    @CanIgnoreReturnValue
    public SystemSettings disableCommandLog() {
        this.commandLog = false;
        return this;
    }

    /**
     * Configures the system context to store system events.
     *
     * @return self, for method chaining
     * @see #forgetEvents()
     */
    @CanIgnoreReturnValue
    public SystemSettings persistEvents() {
        this.storeEvents = true;
        return this;
    }

    /**
     * Configures the system context NOT to store system events for better performance.
     *
     * <p>This is the default setting.
     *
     * @return self, for method chaining
     * @see #persistEvents()
     */
    @CanIgnoreReturnValue
    public SystemSettings forgetEvents() {
        this.storeEvents = false;
        return this;
    }

    /**
     * Configures the system context to post system events in parallel.
     *
     * <p>The events are posted using the {@link ForkJoinPool#commonPool() common pool}.
     *
     * <p>This is the default setting in a production environment.
     *
     * @return self, for method chaining
     *
     * @see #useCustomPostingExecutor(Executor)
     * @see #disableParallelPosting()
     */
    @CanIgnoreReturnValue
    public SystemSettings enableParallelPosting() {
        this.parallelPosting = true;
        this.customExecutor = defaultExecutor;
        return this;
    }

    /**
     * Configures the system context NOT to post system events in parallel.
     *
     * <p>Choosing this configuration option may affect performance.
     *
     * <p>This is the default setting in test environment.
     *
     * @return self for method chaining
     * @see #enableParallelPosting()
     */
    @CanIgnoreReturnValue
    public SystemSettings disableParallelPosting() {
        this.parallelPosting = false;
        this.customExecutor = null;
        return this;
    }

    /**
     * Configures the system context to post system events using the given {@code Executor}.
     *
     * <p>Please note, this setting can be configured only if {@link #postEventsInParallel()} is
     * enabled.
     *
     * @return self for method chaining
     *
     * @see #enableParallelPosting()
     * @see #useDefaultPostingExecutor()
     */
    @CanIgnoreReturnValue
    public SystemSettings useCustomPostingExecutor(Executor executor) {
        checkNotNull(executor);
        checkState(parallelPosting);
        this.customExecutor = executor;
        return this;
    }

    /**
     * Configures the system context to post system events using
     * the {@link ForkJoinPool#commonPool() common pool}.
     *
     * <p>Please note, this setting can be configured only if parallel posting of events
     * {@linkplain #postEventsInParallel() is enabled}.
     *
     * @return self for method chaining
     *
     * @see #enableParallelPosting()
     * @see #useCustomPostingExecutor(Executor)
     */
    @CanIgnoreReturnValue
    public SystemSettings useDefaultPostingExecutor() {
        checkState(parallelPosting);
        this.customExecutor = defaultExecutor;
        return this;
    }

    @Internal
    @Override
    public boolean includeCommandLog() {
        return commandLog;
    }

    @Internal
    @Override
    public boolean includePersistentEvents() {
        return storeEvents;
    }

    @Internal
    @Override
    public boolean postEventsInParallel() {
        return parallelPosting;
    }

    /**
     * Copies these settings into an immutable feature set.
     */
    SystemConfig freeze() {
        return new SystemConfig(commandLog, storeEvents, customExecutor);
    }

    @SuppressWarnings({"NonFinalFieldReferenceInEquals", "OverlyComplexBooleanExpression"})
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SystemSettings settings)) {
            return false;
        }
        return commandLog == settings.commandLog &&
                storeEvents == settings.storeEvents &&
                parallelPosting == settings.parallelPosting &&
                Objects.equals(customExecutor, settings.customExecutor);
    }

    @SuppressWarnings("NonFinalFieldReferencedInHashCode")
    @Override
    public int hashCode() {
        return hash(commandLog, storeEvents, parallelPosting);
    }
}
