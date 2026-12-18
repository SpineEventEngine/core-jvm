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

import io.spine.server.model.ParameterSpec;
import io.spine.server.model.ReceptorRules;
import io.spine.server.model.ReturnTypes;
import io.spine.server.type.EventEnvelope;

import java.lang.reflect.Method;

/**
 * The signature of {@link EventReactorMethod}.
 */
final class EventReactorSignature extends EventAcceptingSignature<EventReactorMethod> {

    private static final ReceptorRules RULES = ReceptorRules.REACT;
    private static final ReturnTypes TYPES = ReturnTypes.of(RULES);

    EventReactorSignature() {
        super(annotationOf(RULES));
    }

    @Override
    protected ReturnTypes returnTypes() {
        return TYPES;
    }

    @Override
    public EventReactorMethod create(Method method, ParameterSpec<EventEnvelope> params) {
        return new EventReactorMethod(method, params);
    }

    /**
     * Tells that the method may state that a reaction isn't needed by returning
     * {@link io.spine.server.event.NoReaction NoReaction}.
     */
    @Override
    public boolean mayReturnIgnored() {
        return RULES.getMayReturnIgnored();
    }
}
