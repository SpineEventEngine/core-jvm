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
import io.spine.server.model.Receptor;
import io.spine.server.model.ReceptorRules;
import io.spine.server.model.ReceptorSignature;
import io.spine.server.model.ReturnTypes;
import io.spine.server.type.CommandClass;
import io.spine.server.type.CommandEnvelope;

import java.util.Optional;

/**
 * The signature of a method, that accepts {@code Command} envelopes as parameter values.
 *
 * @param <H> the type of {@link Receptor} whose signature this is
 */
abstract class CommandAcceptingSignature
        <H extends Receptor<?, CommandClass, CommandEnvelope>>
        extends ReceptorSignature<H, CommandEnvelope> {

    private final ReceptorRules rules;
    private final ReturnTypes returnTypes;

    CommandAcceptingSignature(ReceptorRules rules) {
        super(annotationOf(rules));
        this.rules = rules;
        this.returnTypes = ReturnTypes.of(rules);
    }

    @Override
    public AllowedParams<CommandEnvelope> params() {
        return CommandAcceptingMethodParams.ALLOWED;
    }

    @Override
    protected ReturnTypes returnTypes() {
        return returnTypes;
    }

    /**
     * Returns {@code RejectionThrowable.class} wrapped into {@code Optional}.
     *
     * <p>The methods accepting commands may reject the command by throwing {@linkplain
     * io.spine.base.RejectionThrowable command rejections} that are based on
     * {@code RejectionThrowable}.
     */
    @Override
    protected Optional<Class<? extends Throwable>> allowedThrowable() {
        return throwableAllowedBy(rules);
    }

    /**
     * Tells that a command-accepting method never returns an ignored result.
     */
    @Override
    public boolean mayReturnIgnored() {
        return rules.getMayReturnIgnored();
    }

    /**
     * Allowed combinations of parameters in the methods, that accept {@code Command}s.
     */
    @Immutable
    private enum CommandAcceptingMethodParams implements ParameterSpec<CommandEnvelope> {

        MESSAGE(ParamsRule.COMMAND) {

            @Override
            public ExtractedArguments extractArguments(CommandEnvelope envelope) {
                return ExtractedArguments.ofOne(envelope.message());
            }
        },

        MESSAGE_AND_CONTEXT(ParamsRule.COMMAND_AND_CONTEXT) {
            @Override
            public ExtractedArguments extractArguments(CommandEnvelope cmd) {
                return ExtractedArguments.ofTwo(cmd.message(), cmd.context());
            }
        };

        private static final AllowedParams<CommandEnvelope> ALLOWED = new AllowedParams<>(values());

        private final ParamsRule rule;

        CommandAcceptingMethodParams(ParamsRule rule) {
            this.rule = rule;
        }

        @Override
        public boolean matches(MethodParams params) {
            return rule.matches(params);
        }
    }
}
