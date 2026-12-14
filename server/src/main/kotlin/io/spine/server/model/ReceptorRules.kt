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
import io.spine.server.model.ParamsRule.COMMAND
import io.spine.server.model.ParamsRule.COMMAND_AND_CONTEXT
import io.spine.server.model.ParamsRule.EVENT
import io.spine.server.model.ParamsRule.EVENT_AND_CONTEXT
import io.spine.server.model.ParamsRule.REJECTION_AND_COMMAND
import io.spine.server.model.ParamsRule.REJECTION_AND_COMMAND_CONTEXT
import io.spine.server.model.ParamsRule.REJECTION_COMMAND_AND_CONTEXT
import io.spine.server.model.ParamsRule.STATE
import io.spine.server.model.ParamsRule.STATE_AND_EVENT_CONTEXT
import io.spine.server.model.ResultRule.Companion.iterable
import io.spine.server.model.ResultRule.Companion.optional
import io.spine.server.model.ResultRule.Companion.single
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
public enum class ReceptorRules(
    public val annotation: KClass<out Annotation>,
    public val params: List<ParamsRule>,
    public val results: List<ResultRule>,
    public val prohibitedResults: List<ResultRule>,
    public val mayReturnIgnored: Boolean,
    public val allowedThrowable: KClass<out Throwable>?
) {

    /**
     * The rules for the receptors marked with [Assign].
     */
    ASSIGN(
        annotation = Assign::class,
        params = anyOf(
            COMMAND,
            COMMAND_AND_CONTEXT
        ),
        results = anyOf(
            single<EventMessage>(),
            iterable<EventMessage>()
        ),
        prohibitedResults = none(),
        mayReturnIgnored = false,
        allowedThrowable = RejectionThrowable::class
    ),

    /**
     * The rules for the receptors marked with [Command] which substitute a command.
     */
    COMMAND_SUBSTITUTE(
        annotation = Command::class,
        params = anyOf(
            COMMAND,
            COMMAND_AND_CONTEXT
        ),
        results = anyOf(
            single<CommandMessage>(),
            iterable<CommandMessage>()
        ),
        prohibitedResults = none(),
        mayReturnIgnored = false,
        allowedThrowable = RejectionThrowable::class
    ),

    /**
     * The rules for the receptors marked with [Command] which react to an event.
     */
    COMMAND_REACTION(
        annotation = Command::class,
        params = anyOf(
            EVENT,
            EVENT_AND_CONTEXT,
            REJECTION_AND_COMMAND_CONTEXT
        ),
        results = anyOf(
            single<CommandMessage>(),
            iterable<CommandMessage>(),
            optional<CommandMessage>()
        ),
        prohibitedResults = none(),
        mayReturnIgnored = true,
        allowedThrowable = null
    ),

    /**
     * The rules for the receptors marked with [React].
     */
    REACT(
        annotation = React::class,
        params = eventsAndRejections,
        results = anyOf(
            single<EventMessage>(),
            iterable<EventMessage>(),
            optional<EventMessage>()
        ),
        prohibitedResults = anyOf(
            single<RejectionMessage>(),
            iterable<RejectionMessage>(),
            optional<RejectionMessage>()
        ),
        mayReturnIgnored = true,
        allowedThrowable = null
    ),

    /**
     * The rules for the receptors marked with [Subscribe].
     */
    SUBSCRIBE(
        annotation = Subscribe::class,
        params = eventsAndRejections.plusAnyOf(
            STATE,
            STATE_AND_EVENT_CONTEXT
        ),
        results = none(),
        prohibitedResults = none(),
        mayReturnIgnored = true,
        allowedThrowable = null
    );

    /**
     * Tells if the first parameter of the receptors is a command.
     *
     * It is so if every list of [params] starts with a command.
     */
    public val firstParamIsCommand: Boolean = params.all { it.firstIsCommand }

    override fun toString(): String {
        val variant = when {
            entries.count { it.annotation == annotation } == 1 -> ""
            firstParamIsCommand -> " accepting a command"
            else -> " accepting an event"
        }
        return "ReceptorRules(@${annotation.simpleName}$variant)"
    }

    /**
     * Provides the definitions which the rules of all the receptors share.
     */
    public companion object {

        /**
         * The ID of the suppression which turns off the compile-time checks
         * of receptor signatures for a method or a class.
         *
         * The checks include those of the contract which a receptor overrides,
         * and of the argument filters on receptors that cannot have them.
         *
         * It is `@Suppress("ReceptorSignature")` in Kotlin and
         * `@SuppressWarnings("ReceptorSignature")` in Java. The runtime ignores it,
         * so a class with an invalid receptor signature is rejected anyway.
         * The suppression allows compiling such classes for tests.
         */
        public const val SUPPRESSION_ID: String = "ReceptorSignature"

        /**
         * The results which are never posted, as they tell that the receptor did nothing.
         *
         * The results are the default instances of their types. The checks which need
         * the types take them from the instances.
         */
        @JvmField
        public val ignoredResults: List<Message> = anyOf(
            NoReaction.getDefaultInstance(),
            DoNothing.getDefaultInstance(),
            Empty.getDefaultInstance()
        )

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
            val rules = entries.filter { it.annotation == annotation }
            require(rules.isNotEmpty()) {
                "`@${annotation.simpleName}` is not a receptor annotation."
            }
            return rules.singleOrNull()
                ?: rules.first { it.firstParamIsCommand == firstParamIsCommand }
        }
    }
}

/**
 * The lists of parameters of the receptors which accept events or rejections.
 *
 * The list is top-level, as the entries of [ReceptorRules] are created before
 * its companion object.
 */
private val eventsAndRejections: List<ParamsRule> = anyOf(
    EVENT,
    EVENT_AND_CONTEXT,
    REJECTION_AND_COMMAND_CONTEXT,
    REJECTION_AND_COMMAND,
    REJECTION_COMMAND_AND_CONTEXT
)

/**
 * Tells that a receptor may have no items of the kind, such as results.
 */
@Suppress("NOTHING_TO_INLINE") // Only reads better than `ImmutableList.of()`.
private inline fun <T> none(): List<T> = ImmutableList.of()

/**
 * Lists the alternatives a receptor may have, such as its lists of parameters
 * or its results.
 *
 * The list is unmodifiable.
 */
private fun <T : Any> anyOf(vararg items: T): List<T> = ImmutableList.copyOf(items)

/**
 * Lists these alternatives followed by the given ones.
 *
 * The list is unmodifiable.
 */
private fun <T : Any> List<T>.plusAnyOf(vararg more: T): List<T> =
    ImmutableList.builder<T>()
        .addAll(this)
        .addAll(more.asList())
        .build()
