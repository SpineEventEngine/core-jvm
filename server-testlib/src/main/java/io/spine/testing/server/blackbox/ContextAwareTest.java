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

package io.spine.testing.server.blackbox;

import com.google.errorprone.annotations.OverridingMethodsMustInvokeSuper;
import io.spine.base.CommandMessage;
import io.spine.server.BoundedContextBuilder;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import static java.util.Objects.requireNonNull;

/**
 * Abstract base for test suites based on {@link BlackBox}.
 *
 * <p>Such a test suite creates a new instance of {@link io.spine.server.BoundedContext
 * BoundedContext} using a builder that implementing classes must {@linkplain #contextBuilder()
 * provide}. The context under test is created {@linkplain BeforeEach before each} test method
 * and closed {@linkplain AfterEach after each} test method automatically.
 *
 * <p>Testing methods {@linkplain #context() obtain the context} for:
 * <ol>
 *     <li>Sending signals to the context under test via {@code receivesXxx()} methods, such as
 *         {@link BlackBox#receivesCommand(CommandMessage) receivesCommand()}.
 *     <li>Asserting results of handling the signals via {@code assertXxx()} methods,
 *     e.g. {@link BlackBox#assertEvents() assertEvents()}.
 * </ol>
 *
 * <p>Test suites derived from this class must NOT close the context directly. Doing so will fail
 * the test.
 */
public abstract class ContextAwareTest {

    private @Nullable BlackBox context;

    /**
     * Creates a new builder for the Bounded Context under test.
     */
    protected abstract BoundedContextBuilder contextBuilder();

    @BeforeEach
    @OverridingMethodsMustInvokeSuper
    protected void createContext() {
        var contextBuilder = contextBuilder();
        requireNonNull(contextBuilder,
                       "`contextBuilder()` must return a non-null `BoundedContextBuilder`.");
        context = BlackBox.from(contextBuilder);
    }

    @AfterEach
    @OverridingMethodsMustInvokeSuper
    protected void closeContext() {
        context().close();
        context = null;
    }

    /**
     * Obtains test configuration and assertion API for the Bounded Context under test.
     */
    protected BlackBox context() {
        return requireNonNull(
                context,
                "The `BoundedContext` under the test is already destroyed or not yet created."
        );
    }
}
