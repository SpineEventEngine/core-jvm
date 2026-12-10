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
import com.google.protobuf.Message
import io.spine.base.CommandMessage
import io.spine.base.EntityState
import io.spine.base.EventMessage
import io.spine.base.RejectionMessage
import io.spine.code.proto.EntityStateOption
import io.spine.core.CommandContext
import io.spine.core.EventContext
import io.spine.type.TypeName
import kotlin.reflect.KClass

/**
 * How the type of a parameter is matched against the type of a rule.
 */
public enum class TypeMatch {

    /**
     * The parameter is a class, not an interface, which implements the interface of the rule.
     */
    IMPLEMENTING,

    /**
     * The parameter is the class of the rule itself.
     */
    EXACTLY
}

/**
 * The rule for one parameter of a receptor.
 *
 * @property type The type the parameter is matched against.
 * @property match How the parameter is matched against the [type].
 */
@Immutable
public data class ParamRule(
    public val type: KClass<*>,
    public val match: TypeMatch
) {

    init {
        require(match != TypeMatch.IMPLEMENTING || type.java.isInterface) {
            "`${type.qualifiedName}` must be an interface to be implemented."
        }
    }

    /**
     * Obtains the matcher which applies this rule to a class of a parameter.
     */
    internal fun matcher(): TypeMatcher = when (match) {
        TypeMatch.IMPLEMENTING -> TypeMatcher.classImplementing(type.java)
        TypeMatch.EXACTLY -> TypeMatcher.exactly(type.java)
    }
}

/**
 * One of the lists of parameters which a receptor may have.
 *
 * The instances are the constants of the companion object, which hold unmodifiable lists.
 *
 * @property params The rules for the parameters, in the order of the parameters.
 * @property requiresEntityOption Tells if the type of the first parameter must be
 *   an entity state declared with the `(entity)` option.
 */
@Immutable
@ConsistentCopyVisibility
public data class ParamsRule internal constructor(
    public val params: List<ParamRule>,
    public val requiresEntityOption: Boolean = false
) {

    private val matchers: List<TypeMatcher> by lazy {
        params.map { it.matcher() }
    }

    /**
     * Tells if the given parameters of a method match this rule.
     */
    public fun matches(methodParams: MethodParams): Boolean =
        methodParams.match(matchers) && (!requiresEntityOption || methodParams.firstIsEntity())

    /**
     * Tells if the first parameter is an entity state declared with the `(entity)` option.
     *
     * Called only after the matchers have passed, so the first parameter is
     * an entity state, which is a message.
     */
    private fun MethodParams.firstIsEntity(): Boolean {
        @Suppress("UNCHECKED_CAST") // The first parameter is a message, see the doc.
        val state = type(0) as Class<out Message>
        return EntityStateOption.valueOf(TypeName.of(state).messageDescriptor()).isPresent
    }

    /**
     * Provides the lists of parameters which receptors of different kinds share.
     */
    public companion object {

        private fun rule(
            vararg params: ParamRule,
            requiresEntityOption: Boolean = false
        ): ParamsRule = ParamsRule(ImmutableList.copyOf(params), requiresEntityOption)

        private val command = ParamRule(CommandMessage::class, TypeMatch.IMPLEMENTING)
        private val commandContext = ParamRule(CommandContext::class, TypeMatch.EXACTLY)
        private val event = ParamRule(EventMessage::class, TypeMatch.IMPLEMENTING)
        private val eventContext = ParamRule(EventContext::class, TypeMatch.EXACTLY)
        private val rejection = ParamRule(RejectionMessage::class, TypeMatch.IMPLEMENTING)
        private val state = ParamRule(EntityState::class, TypeMatch.IMPLEMENTING)

        /**
         * A command.
         */
        @JvmField
        public val COMMAND: ParamsRule = rule(command)

        /**
         * A command and its context.
         */
        @JvmField
        public val COMMAND_AND_CONTEXT: ParamsRule = rule(command, commandContext)

        /**
         * An event, which may be a rejection.
         */
        @JvmField
        public val EVENT: ParamsRule = rule(event)

        /**
         * An event and its context.
         */
        @JvmField
        public val EVENT_AND_CONTEXT: ParamsRule = rule(event, eventContext)

        /**
         * A rejection and the context of the rejected command.
         */
        @JvmField
        public val REJECTION_AND_COMMAND_CONTEXT: ParamsRule =
            rule(rejection, commandContext)

        /**
         * A rejection and the rejected command.
         */
        @JvmField
        public val REJECTION_AND_COMMAND: ParamsRule = rule(rejection, command)

        /**
         * A rejection, the rejected command, and its context.
         */
        @JvmField
        public val REJECTION_COMMAND_AND_CONTEXT: ParamsRule =
            rule(rejection, command, commandContext)

        /**
         * An entity state declared with the `(entity)` option.
         */
        @JvmField
        public val STATE: ParamsRule = rule(state, requiresEntityOption = true)

        /**
         * An entity state declared with the `(entity)` option, and the context of the event
         * which changed the state.
         */
        @JvmField
        public val STATE_AND_EVENT_CONTEXT: ParamsRule =
            rule(state, eventContext, requiresEntityOption = true)
    }
}
