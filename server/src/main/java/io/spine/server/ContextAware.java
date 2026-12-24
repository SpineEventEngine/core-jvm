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

package io.spine.server;

import io.spine.annotation.Internal;

import com.google.errorprone.annotations.OverridingMethodsMustInvokeSuper;

import static com.google.common.base.Preconditions.checkState;

/**
 * A structural part of a Bounded Context that is aware of the other parts.
 */
@Internal
public interface ContextAware {

    /**
     * Registers this instance as a part of the given Bounded Context.
     *
     * <p>This method should be only called once. However, it is allowed to register a single
     * instance many times with the <strong>same</strong> Bounded Context. If the same instance is
     * registered with different Contexts, a runtime exception is thrown.
     *
     * @param context
     *         the Context to which this instance belongs
     */
    void registerWith(BoundedContext context);

    /**
     * Determines if this instance is already registered with a Bounded Context.
     */
    boolean isRegistered();

    /**
     * Unregisters this instance from the Bounded Context with which this instance
     * was {@linkplain #registerWith(BoundedContext) registered before}.
     *
     * <p>The default implementation checks if this instance is registered and does nothing else.
     * Override this method to perform additional actions, making sure to call the super method.
     */
    @OverridingMethodsMustInvokeSuper
    default void unregister() {
        checkRegistered();
    }

    /**
     * Verifies that this instance is already registered.
     *
     * <p>Throws an {@code IllegalStateException} if not registered.
     */
    default void checkRegistered() {
        checkState(isRegistered(), "%s is NOT registered.", this);
    }

    /**
     * Verifies that this instance is NOT registered yet.
     *
     * <p>Throws an {@code IllegalStateException} if already registered.
     */
    default void checkNotRegistered() {
        checkState(!isRegistered(), "`%s` is already registered.", this);
    }
}
