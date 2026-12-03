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

import com.google.common.collect.ImmutableList;
import com.google.errorprone.annotations.Immutable;
import io.spine.base.EntityState;
import io.spine.code.proto.EntityStateOption;
import io.spine.core.EventContext;
import io.spine.server.model.ExtractedArguments;
import io.spine.server.model.MethodParams;
import io.spine.server.model.ParameterSpec;
import io.spine.server.model.TypeMatcher;
import io.spine.server.type.EventEnvelope;
import io.spine.system.server.event.EntityStateChanged;
import io.spine.type.TypeName;

import static com.google.common.base.Preconditions.checkArgument;
import static io.spine.protobuf.AnyPacker.unpack;
import static io.spine.server.model.TypeMatcher.classImplementing;
import static io.spine.server.model.TypeMatcher.exactly;

/**
 * A {@link ParameterSpec} of an entity state subscriber method.
 */
@Immutable
enum StateSubscriberSpec implements ParameterSpec<EventEnvelope> {

    MESSAGE(classImplementing(EntityState.class)) {
        @Override
        protected ExtractedArguments arrangeArguments(EntityState<?> state, EventEnvelope event) {
            return ExtractedArguments.ofOne(state);
        }
    },

    MESSAGE_AND_EVENT_CONTEXT(classImplementing(EntityState.class), exactly(EventContext.class)) {
        @Override
        protected ExtractedArguments arrangeArguments(EntityState<?> state, EventEnvelope event) {
            return ExtractedArguments.ofTwo(state, event.context());
        }
    };

    private final ImmutableList<TypeMatcher> criteria;

    StateSubscriberSpec(TypeMatcher... criteria) {
        this.criteria = ImmutableList.copyOf(criteria);
    }

    @Override
    public boolean matches(MethodParams params) {
        if (!params.match(criteria)) {
            return false;
        }
        @SuppressWarnings("unchecked") // Checked above.
        var firstParameter =
                (Class<? extends EntityState<?>>) params.type(0);
        var entityOption = EntityStateOption.valueOf(TypeName.of(firstParameter)
                                                             .messageDescriptor());
        return entityOption.isPresent();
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
