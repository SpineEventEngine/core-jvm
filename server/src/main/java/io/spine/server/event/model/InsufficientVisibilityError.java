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

package io.spine.server.event.model;

import io.spine.annotation.Internal;
import io.spine.core.BoundedContextName;
import io.spine.server.model.ModelError;
import io.spine.type.TypeName;

import java.io.Serial;

import static java.lang.String.format;

/**
 * An exception thrown when a receptor of a Bounded Context subscribes to the updates of
 * an internal entity state that the context does not serve.
 *
 * <p>An entity state is internal if its type is marked with the {@code (internal_type)} option.
 * Without this option, a state is also internal if its deprecated {@code (entity).visibility}
 * is {@code NONE}, or, with no visibility either, if its file has the {@code (internal_all)}
 * option.
 */
public final class InsufficientVisibilityError extends ModelError {

    @Serial
    private static final long serialVersionUID = 0L;

    /**
     * Creates a new instance.
     *
     * @param stateType
     *         the type of the internal entity state
     * @param receptor
     *         the receptor that subscribes to the updates of the state
     * @param context
     *         the name of the Bounded Context of the receptor
     */
    @Internal
    public InsufficientVisibilityError(TypeName stateType,
                                       Object receptor,
                                       BoundedContextName context) {
        super(formatMessage(stateType, receptor, context));
    }

    private static String formatMessage(TypeName stateType,
                                        Object receptor,
                                        BoundedContextName context) {
        return format("`%s` cannot subscribe to the updates of `%s`: the state is internal" +
                              " to the Bounded Context that serves it," +
                              " and the Bounded Context `%s` does not serve it.",
                      receptor, stateType, context.getValue());
    }
}
