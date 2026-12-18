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

import com.google.common.collect.ObjectArrays;
import io.spine.base.EntityState;
import io.spine.server.model.AllowedParams;
import io.spine.server.model.ParameterSpec;
import io.spine.server.model.ReceptorRules;
import io.spine.server.model.ReturnTypes;
import io.spine.server.type.EventEnvelope;

import java.lang.reflect.Method;

/**
 * A signature of {@link SubscriberMethod}.
 */
public class SubscriberSignature extends EventAcceptingSignature<SubscriberMethod> {

    private static final ReceptorRules RULES = ReceptorRules.SUBSCRIBE;
    private static final ReturnTypes TYPES = ReturnTypes.of(RULES);
    private static final AllowedParams<EventEnvelope> PARAMS = new AllowedParams<>(combinedSpecs());

    private static ParameterSpec<EventEnvelope>[] combinedSpecs() {
        ParameterSpec<EventEnvelope>[] eventParams = EventAcceptingMethodParams.values();
        ParameterSpec<EventEnvelope>[] stateParams = StateSubscriberSpec.values();
        @SuppressWarnings("unchecked") // ensured by the content of the merged arrays.
        ParameterSpec<EventEnvelope>[] result =
                ObjectArrays.concat(eventParams, stateParams, ParameterSpec.class);
        return result;
    }

    public SubscriberSignature() {
        super(annotationOf(RULES));
    }

    @Override
    protected ReturnTypes returnTypes() {
        return TYPES;
    }

    @Override
    public AllowedParams<EventEnvelope> params() {
        return PARAMS;
    }

    @Override
    public SubscriberMethod create(Method method, ParameterSpec<EventEnvelope> params) {
        return isEntitySubscriber(method)
               ? new StateSubscriberMethod(method, params)
               : new EventSubscriberMethod(method, params);
    }

    /**
     * This method never returns any results.
     */
    @Override
    public boolean mayReturnIgnored() {
        return RULES.getMayReturnIgnored();
    }

    private static boolean isEntitySubscriber(Method method) {
        var firstParam = method.getParameterTypes()[0];
        return EntityState.class.isAssignableFrom(firstParam);
    }
}
