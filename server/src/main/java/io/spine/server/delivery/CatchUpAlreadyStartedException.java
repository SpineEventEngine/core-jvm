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

import com.google.common.base.Joiner;
import com.google.common.collect.ImmutableSet;
import io.spine.type.TypeName;
import org.jspecify.annotations.Nullable;

import java.io.Serial;
import java.util.Set;

import static java.lang.String.format;

/**
 * An exception telling that the projection catch-up cannot be started, since some of the requested
 * entities are already catching up.
 */
public final class CatchUpAlreadyStartedException extends IllegalStateException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final TypeName projectionStateType;
    private final @Nullable ImmutableSet<Object> requestedIds;

    CatchUpAlreadyStartedException(TypeName type, @Nullable Set<?> ids) {
        super();
        projectionStateType = type;
        requestedIds = ids == null ? null : ImmutableSet.copyOf(ids);
    }

    @Override
    public String getMessage() {
        var message = format(
                "Cannot start the catch-up for the `%s` Projection, `%s`. " +
                        "Another catch-up is already in progress.",
                projectionStateType, targetsAsString());
        return message;
    }

    /**
     * Returns the name of the state type of the projection for which the catch-up was requested.
     */
    public TypeName projectionStateType() {
        return projectionStateType;
    }

    /**
     * Returns the IDs of the targets that were asked to catch up.
     *
     * <p>If all the projection entities were specified as a target, returns an empty {@code Set}.
     */
    public ImmutableSet<Object> requestedIds() {
        return requestedIds == null? ImmutableSet.of() : requestedIds;
    }

    private String targetsAsString() {
        if (requestedIds == null) {
            return "[all instances]";
        }
        return Joiner.on(',')
                     .join(requestedIds);
    }
}
