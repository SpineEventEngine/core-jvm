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
import io.spine.server.model.AllowedParams;
import io.spine.server.model.ExtractedArguments;
import io.spine.server.model.MethodParams;
import io.spine.server.model.ParameterSpec;
import io.spine.server.model.ParamsRule;
import io.spine.server.type.EventEnvelope;

import static io.spine.server.model.ExtractedArguments.ofOne;
import static io.spine.server.model.ExtractedArguments.ofTree;
import static io.spine.server.model.ExtractedArguments.ofTwo;

/**
 * Allowed combinations of parameters for the methods that accept {@code Event}s.
 */
@Immutable
enum EventAcceptingMethodParams implements ParameterSpec<EventEnvelope> {

    MESSAGE(ParamsRule.EVENT) {
        @Override
        public ExtractedArguments extractArguments(EventEnvelope event) {
            return ofOne(event.message());
        }
    },

    MESSAGE_EVENT_CTX(ParamsRule.EVENT_AND_CONTEXT) {
        @Override
        public ExtractedArguments extractArguments(EventEnvelope event) {
            return ofTwo(event.message(), event.context());
        }
    },

    MESSAGE_COMMAND_CTX(ParamsRule.REJECTION_AND_COMMAND_CONTEXT) {
        @Override
        public ExtractedArguments extractArguments(EventEnvelope event) {
            var re = new RejectionEnvelope(event);
            return ofTwo(re.rejectionMessage(), re.commandContext());
        }
    },

    MESSAGE_COMMAND_MSG(ParamsRule.REJECTION_AND_COMMAND) {
        @Override
        public boolean acceptsCommand() {
            return true;
        }

        @Override
        public ExtractedArguments extractArguments(EventEnvelope event) {
            var re = new RejectionEnvelope(event);
            return ofTwo(re.rejectionMessage(), re.commandMessage());
        }
    },

    MESSAGE_COMMAND_MSG_COMMAND_CTX(ParamsRule.REJECTION_COMMAND_AND_CONTEXT) {
        @Override
        public boolean acceptsCommand() {
            return true;
        }

        @Override
        public ExtractedArguments extractArguments(EventEnvelope event) {
            var re = new RejectionEnvelope(event);
            return ofTree(re.rejectionMessage(), re.commandMessage(), re.commandContext());
        }
    };

    private static final AllowedParams<EventEnvelope> PARAMS = new AllowedParams<>(values());

    private final ParamsRule rule;

    EventAcceptingMethodParams(ParamsRule rule) {
        this.rule = rule;
    }

    /**
     * Obtains specification of parameters allowed for event-handling methods.
     */
    static AllowedParams<EventEnvelope> allowed() {
        return PARAMS;
    }

    @Override
    public boolean matches(MethodParams params) {
        return rule.matches(params);
    }

    /**
     * Verifies if command message is one of the expected parameters.
     */
    public boolean acceptsCommand() {
        return false;
    }
}
