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

package io.spine.server.model.given.method;

import com.google.common.collect.ImmutableSet;
import io.spine.server.model.AccessModifier;
import io.spine.server.model.AllowedParams;
import io.spine.server.model.ReceptorSignature;
import io.spine.server.model.ParameterSpec;
import io.spine.server.model.ReturnTypes;
import io.spine.server.type.EventEnvelope;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;

import static io.spine.server.model.AccessModifier.PUBLIC;
import static io.spine.server.model.ReturnTypes.onlyVoid;

public class OneParamSignature extends ReceptorSignature<OneParamMethod, EventEnvelope> {

    public OneParamSignature() {
        super(Annotation.class);
    }

    @Override
    public AllowedParams<EventEnvelope> params() {
        return new AllowedParams<>(OneParamSpec.values());
    }

    @Override
    protected ImmutableSet<AccessModifier> modifier() {
        return ImmutableSet.of(PUBLIC);
    }

    @Override
    protected ReturnTypes returnTypes() {
        return onlyVoid();
    }

    @Override
    public OneParamMethod create(Method method, ParameterSpec<EventEnvelope> params) {
        return new OneParamMethod(method, params);
    }

    @Override
    public boolean mayReturnIgnored() {
        return true;
    }
}
