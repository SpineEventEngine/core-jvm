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

package io.spine.server.command.model;

import com.google.errorprone.annotations.Immutable;
import io.spine.server.model.AllowedParams;
import io.spine.server.model.ExtractedArguments;
import io.spine.server.model.MethodParams;
import io.spine.server.model.ParameterSpec;
import io.spine.server.model.ParamsRule;
import io.spine.server.model.ReceptorRules;
import io.spine.server.model.ReceptorSignature;
import io.spine.server.model.ReturnTypes;
import io.spine.server.type.EventEnvelope;

import java.lang.reflect.Method;

/**
 * A signature of {@link CommandingReaction}.
 */
public class CommandReactionSignature
        extends ReceptorSignature<CommandingReaction, EventEnvelope> {

    private static final ReceptorRules RULES = ReceptorRules.COMMAND_REACTION;
    private static final ReturnTypes TYPES = ReturnTypes.of(RULES);

    CommandReactionSignature() {
        super(annotationOf(RULES));
    }

    @Override
    public AllowedParams<EventEnvelope> params() {
        return CommandReactionParams.ALLOWED;
    }

    @Override
    protected ReturnTypes returnTypes() {
        return TYPES;
    }

    @Override
    public CommandingReaction create(Method method, ParameterSpec<EventEnvelope> params) {
        return new CommandingReaction(method, params);
    }

    /**
     * Tells that the method may state that a reaction isn't needed by returning
     * {@link io.spine.server.command.DoNothing DoNothing}.
     */
    @Override
    public boolean mayReturnIgnored() {
        return RULES.getMayReturnIgnored();
    }

    /**
     * {@inheritDoc}
     *
     * @implNote This method distinguishes
     * {@linkplain io.spine.server.command.Command Commander} methods one from another,
     * as they use the same annotation, but have a different parameter list.
     * It skips the methods whose first parameter
     * {@linkplain MethodParams#firstIsCommand(Method) is} a {@code Command} message.
     */
    @Override
    @SuppressWarnings("PMD.SimplifyBooleanReturns" /* Keep this way for better readability. */ )
    protected boolean skipMethod(Method method) {
        var parentResult = !super.skipMethod(method);
        if (parentResult) {
            return MethodParams.firstIsCommand(method);
        }
        return true;
    }

    /**
     * Allowed combinations of parameters for
     * {@linkplain CommandingReaction Command reaction} methods.
     */
    @Immutable
    private enum CommandReactionParams implements ParameterSpec<EventEnvelope> {

        MESSAGE(ParamsRule.EVENT) {

            @Override
            public ExtractedArguments extractArguments(EventEnvelope event) {
                return ExtractedArguments.ofOne(event.message());
            }
        },

        EVENT_AND_EVENT_CONTEXT(ParamsRule.EVENT_AND_CONTEXT) {

            @Override
            public ExtractedArguments extractArguments(EventEnvelope event) {
                return  ExtractedArguments.ofTwo(event.message(), event.context());
            }
        },

        REJECTION_AND_COMMAND_CONTEXT(ParamsRule.REJECTION_AND_COMMAND_CONTEXT) {
            @Override
            public ExtractedArguments extractArguments(EventEnvelope event) {
                var originContext = event.context()
                                         .getRejection()
                                         .getCommand()
                                         .getContext();
                return ExtractedArguments.ofTwo(event.message(), originContext);
            }
        };

        private static final AllowedParams<EventEnvelope> ALLOWED = new AllowedParams<>(values());

        private final ParamsRule rule;

        CommandReactionParams(ParamsRule rule) {
            this.rule = rule;
        }

        @Override
        public boolean matches(MethodParams params) {
            return rule.matches(params);
        }
    }
}
