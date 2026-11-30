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

import io.spine.base.EventMessage;
import io.spine.server.model.AbstractReceptor;
import io.spine.server.model.DispatchKey;
import io.spine.server.model.MethodParams;
import io.spine.server.model.ParameterSpec;
import io.spine.server.type.EventClass;
import io.spine.server.type.EventEnvelope;

import java.lang.reflect.Method;

/**
 * An abstract base for methods handling events.
 *
 * @param <T>
 *         the type of the target object
 */
public abstract class EventReceptor<T>
        extends AbstractReceptor<T, EventMessage, EventClass, EventEnvelope>
        implements RejectionHandler<T> {

    /**
     * Creates a new instance to wrap {@code method} on {@code target}.
     *
     * @param method
     *         subscriber method
     */
    EventReceptor(Method method, ParameterSpec<EventEnvelope> parameterSpec) {
        super(method, parameterSpec);
    }

    @Override
    public EventAcceptingMethodParams parameterSpec() {
        return (EventAcceptingMethodParams) super.parameterSpec();
    }

    @Override
    public DispatchKey key() {
        return RejectionHandler.super.key();
    }

    @Override
    public MethodParams params() {
        if (RejectionHandler.super.handlesRejection()) {
            var result = MethodParams.of(rawMethod());
            return result;
        }
        return super.params();
    }
}
