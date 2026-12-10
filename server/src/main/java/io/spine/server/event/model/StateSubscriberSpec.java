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

import com.google.errorprone.annotations.Immutable;
import io.spine.base.EntityState;
import io.spine.server.model.ExtractedArguments;
import io.spine.server.model.MethodParams;
import io.spine.server.model.ParameterSpec;
import io.spine.server.model.ParamsRule;
import io.spine.server.type.EventEnvelope;
import io.spine.system.server.event.EntityStateChanged;

import static com.google.common.base.Preconditions.checkArgument;
import static io.spine.protobuf.AnyPacker.unpack;

/**
 * A {@link ParameterSpec} of an entity state subscriber method.
 */
@Immutable
enum StateSubscriberSpec implements ParameterSpec<EventEnvelope> {

    MESSAGE(ParamsRule.STATE) {
        @Override
        protected ExtractedArguments arrangeArguments(EntityState<?> state, EventEnvelope event) {
            return ExtractedArguments.ofOne(state);
        }
    },

    MESSAGE_AND_EVENT_CONTEXT(ParamsRule.STATE_AND_EVENT_CONTEXT) {
        @Override
        protected ExtractedArguments arrangeArguments(EntityState<?> state, EventEnvelope event) {
            return ExtractedArguments.ofTwo(state, event.context());
        }
    };

    private final ParamsRule rule;

    StateSubscriberSpec(ParamsRule rule) {
        this.rule = rule;
    }

    @Override
    public boolean matches(MethodParams params) {
        return rule.matches(params);
    }

    @Override
    public ExtractedArguments extractArguments(EventEnvelope event) {
        var eventMessage = event.message();
        checkArgument(eventMessage instanceof EntityStateChanged,
                      "Must be an `%s` event.", EntityStateChanged.class.getSimpleName());
        var systemEvent = (EntityStateChanged) eventMessage;
        var state = (EntityState<?>) unpack(systemEvent.getNewState());
        return arrangeArguments(state, event);
    }

    protected abstract ExtractedArguments arrangeArguments(EntityState<?> state, EventEnvelope event);
}
