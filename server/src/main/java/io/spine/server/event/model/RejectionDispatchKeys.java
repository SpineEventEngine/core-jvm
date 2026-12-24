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

import io.spine.base.CommandMessage;
import io.spine.server.model.DispatchKey;
import io.spine.server.model.Methods;
import io.spine.server.type.CommandClass;
import io.spine.server.type.EventClass;
import io.spine.type.Classes;

import java.lang.reflect.Method;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.util.Exceptions.newIllegalArgumentException;

/**
 * A helper utility class that allows creating {@link DispatchKey}s for rejection handling methods.
 */
final class RejectionDispatchKeys {

    /** Prevents instantiation of this utility class. **/
    private RejectionDispatchKeys() {
    }

    /**
     * Creates a new {@code DispatchKey} for a rejection handling method that accepts commands as
     * a second parameter.
     *
     * @implSpec the developer is responsible for verifying that the method actually has a
     *         {@code CommandClass} type as a second parameter.
     */
    static DispatchKey of(EventClass eventClass, Method rawMethod) {
        checkNotNull(eventClass);
        checkNotNull(rawMethod);
        var parameters = rawMethod.getParameterTypes();
        if (parameters.length < 2) {
            throw newIllegalArgumentException(
                    "The method `%s` should have at least 2 parameters, but has `%s`.",
                    Methods.reference(rawMethod), parameters.length
            );
        }
        var secondParameter = parameters[1];
        if (!CommandMessage.class.isAssignableFrom(secondParameter)) {
            throw newIllegalArgumentException(
                    "The method `%s` should have the second parameter" +
                            " assignable from `CommandMessage`, but has `%s`.",
                    Methods.reference(rawMethod), Classes.sourceName(secondParameter)
            );
        }
        @SuppressWarnings("unchecked") // checked above
        var commandMessageClass = (Class<? extends CommandMessage>) secondParameter;
        var commandClass = CommandClass.from(commandMessageClass);
        return new DispatchKey(eventClass.value(), commandClass.value());
    }
}
