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

package io.spine.server.model

import com.google.common.collect.ImmutableList
import com.google.errorprone.annotations.Immutable
import com.google.protobuf.Empty
import com.google.protobuf.Message
import io.spine.base.CommandMessage
import io.spine.base.EventMessage
import io.spine.base.RejectionMessage
import io.spine.base.RejectionThrowable
import io.spine.core.Subscribe
import io.spine.server.command.Assign
import io.spine.server.command.Command
import io.spine.server.command.DoNothing
import io.spine.server.event.NoReaction
import io.spine.server.event.React
import io.spine.server.model.ParamsRule.Companion.COMMAND
import io.spine.server.model.ParamsRule.Companion.COMMAND_AND_CONTEXT
import io.spine.server.model.ParamsRule.Companion.EVENT
import io.spine.server.model.ParamsRule.Companion.EVENT_AND_CONTEXT
import io.spine.server.model.ParamsRule.Companion.REJECTION_AND_COMMAND
import io.spine.server.model.ParamsRule.Companion.REJECTION_AND_COMMAND_CONTEXT
import io.spine.server.model.ParamsRule.Companion.REJECTION_COMMAND_AND_CONTEXT
import io.spine.server.model.ParamsRule.Companion.STATE
import io.spine.server.model.ParamsRule.Companion.STATE_AND_EVENT_CONTEXT
import io.spine.server.model.ResultShape.ITERABLE
import io.spine.server.model.ResultShape.OPTIONAL
import io.spine.server.model.ResultShape.SINGLE
import kotlin.reflect.KClass

/**
 * The rules for the signature of a receptor of one kind.
 *
 * The rules are plain data, so that the checks of the code at compile time apply
 * the same rules as the runtime, which builds its signatures of receptors from them.
 *
 * Each receptor annotation has one set of rules, except [Command], which has two:
 * a method whose first parameter is a command substitutes the command, and any other
 * method reacts to an event.
 *
 * @property annotation The annotation of the receptors.
 * @property firstParamIsCommand Tells if the first parameter of the receptors is a command,
 *   for the annotations which have rules for both cases, or `null` for the others.
 * @property params The lists of parameters a receptor may have.
 * @property results The results a receptor may return, or an empty list if a receptor
 *   must be `void`.
 * @property prohibitedResults The results which a receptor may not return, even though
 *   they match one of the [results].
 * @property mayReturnIgnored Tells if a receptor may return one of the [ignoredResults].
 * @property allowedThrowable The type of `Throwable` a receptor may declare to throw,
 *   along with its subtypes, or `null` if a receptor may throw nothing.
 */
@Immutable
public class ReceptorRules
@Suppress("LongParameterList") // Each parameter is one rule of the signature.
private constructor(
    public val annotation: KClass<out Annotation>,
    public val firstParamIsCommand: Boolean?,
    public val params: List<ParamsRule>,
    public val results: List<ResultRule>,
    public val prohibitedResults: List<ResultRule>,
    public val mayReturnIgnored: Boolean,
    public val allowedThrowable: KClass<out Throwable>?
) {

    override fun toString(): String {
        val variant = when (firstParamIsCommand) {
            true -> " accepting a command"
            false -> " accepting an event"
            null -> ""
        }
        return "ReceptorRules(@${annotation.simpleName}$variant)"
    }

    /**
     * Provides the rules of all the receptors.
     */
    public companion object {

        /**
         * The ID of the suppression which turns off the compile-time checks
         * of receptor signatures for a method or a class.
         *
         * The checks include those of the contract which a receptor overrides.
         *
         * It is `@Suppress("ReceptorSignature")` in Kotlin and
         * `@SuppressWarnings("ReceptorSignature")` in Java. The runtime ignores it,
         * so a class with an invalid receptor signature is rejected anyway.
         * The suppression allows compiling such classes for tests.
         */
        public const val SUPPRESSION_ID: String = "ReceptorSignature"

        private val events = ImmutableList.of(
            EVENT,
            EVENT_AND_CONTEXT,
            REJECTION_AND_COMMAND_CONTEXT,
            REJECTION_AND_COMMAND,
            REJECTION_COMMAND_AND_CONTEXT
        )

        /**
         * The results which are never posted, as they tell that the receptor did nothing.
         *
         * The results are the default instances of their types. The checks which need
         * the types take them from the instances.
         */
        @JvmField
        public val ignoredResults: List<Message> = ImmutableList.of(
            NoReaction.getDefaultInstance(),
            DoNothing.getDefaultInstance(),
            Empty.getDefaultInstance()
        )

        /**
         * The rules for the receptors marked with [Assign].
         */
        @JvmField
        public val ASSIGN: ReceptorRules = ReceptorRules(
            annotation = Assign::class,
            firstParamIsCommand = null,
            params = ImmutableList.of(COMMAND, COMMAND_AND_CONTEXT),
            results = ImmutableList.of(
                ResultRule(SINGLE, EventMessage::class),
                ResultRule(ITERABLE, EventMessage::class)
            ),
            prohibitedResults = ImmutableList.of(),
            mayReturnIgnored = false,
            allowedThrowable = RejectionThrowable::class
        )

        /**
         * The rules for the receptors marked with [Command] which substitute a command.
         */
        @JvmField
        public val COMMAND_SUBSTITUTE: ReceptorRules = ReceptorRules(
            annotation = Command::class,
            firstParamIsCommand = true,
            params = ImmutableList.of(COMMAND, COMMAND_AND_CONTEXT),
            results = ImmutableList.of(
                ResultRule(SINGLE, CommandMessage::class),
                ResultRule(ITERABLE, CommandMessage::class)
            ),
            prohibitedResults = ImmutableList.of(),
            mayReturnIgnored = false,
            allowedThrowable = RejectionThrowable::class
        )

        /**
         * The rules for the receptors marked with [Command] which react to an event.
         */
        @JvmField
        public val COMMAND_REACTION: ReceptorRules = ReceptorRules(
            annotation = Command::class,
            firstParamIsCommand = false,
            params = ImmutableList.of(EVENT, EVENT_AND_CONTEXT, REJECTION_AND_COMMAND_CONTEXT),
            results = ImmutableList.of(
                ResultRule(SINGLE, CommandMessage::class),
                ResultRule(ITERABLE, CommandMessage::class),
                ResultRule(OPTIONAL, CommandMessage::class)
            ),
            prohibitedResults = ImmutableList.of(),
            mayReturnIgnored = true,
            allowedThrowable = null
        )

        /**
         * The rules for the receptors marked with [React].
         */
        @JvmField
        public val REACT: ReceptorRules = ReceptorRules(
            annotation = React::class,
            firstParamIsCommand = null,
            params = events,
            results = ImmutableList.of(
                ResultRule(SINGLE, EventMessage::class),
                ResultRule(ITERABLE, EventMessage::class),
                ResultRule(OPTIONAL, EventMessage::class)
            ),
            prohibitedResults = ImmutableList.of(
                ResultRule(SINGLE, RejectionMessage::class),
                ResultRule(ITERABLE, RejectionMessage::class),
                ResultRule(OPTIONAL, RejectionMessage::class)
            ),
            mayReturnIgnored = true,
            allowedThrowable = null
        )

        /**
         * The rules for the receptors marked with [Subscribe].
         */
        @JvmField
        public val SUBSCRIBE: ReceptorRules = ReceptorRules(
            annotation = Subscribe::class,
            firstParamIsCommand = null,
            params = ImmutableList.builder<ParamsRule>()
                .addAll(events)
                .add(STATE, STATE_AND_EVENT_CONTEXT)
                .build(),
            results = ImmutableList.of(),
            prohibitedResults = ImmutableList.of(),
            mayReturnIgnored = true,
            allowedThrowable = null
        )

        /**
         * The rules of all the receptors.
         */
        @JvmField
        public val all: List<ReceptorRules> =
            ImmutableList.of(ASSIGN, COMMAND_SUBSTITUTE, COMMAND_REACTION, REACT, SUBSCRIBE)

        /**
         * Obtains the rules for a receptor marked with the given annotation.
         *
         * @param annotation The receptor annotation.
         * @param firstParamIsCommand Tells if the first parameter of the receptor is a command.
         *   It chooses between the rules of the annotations which have two sets of rules,
         *   such as [Command], and is ignored for the others.
         * @throws IllegalArgumentException If the annotation is not one of
         *   [all the receptor annotations][Receptors.all].
         */
        @JvmStatic
        public fun of(
            annotation: KClass<out Annotation>,
            firstParamIsCommand: Boolean
        ): ReceptorRules {
            val rules = all.filter { it.annotation == annotation }
            require(rules.isNotEmpty()) {
                "`@${annotation.simpleName}` is not a receptor annotation."
            }
            return rules.singleOrNull()
                ?: rules.first { it.firstParamIsCommand == firstParamIsCommand }
        }
    }
}
