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
import io.spine.server.model.ParamRule.Companion.exactly
import io.spine.server.model.ParamRule.Companion.implementing
import io.spine.server.model.TypeMatch.EXACTLY
import io.spine.server.model.TypeMatch.IMPLEMENTING
import io.spine.type.TypeName
import kotlin.reflect.KClass

/**
 * One of the lists of parameters which a receptor may have.
 *
 * The entries hold unmodifiable lists of the rules for single parameters, which are
 * private to this file.
 *
 * @param params The rules for the parameters, in the order of the parameters.
 */
@Immutable
public enum class ParamsRule(vararg params: ParamRule) {

    /**
     * A command.
     */
    COMMAND(command),

    /**
     * A command and its context.
     */
    COMMAND_AND_CONTEXT(command, commandContext),

    /**
     * An event, which may be a rejection.
     */
    EVENT(event),

    /**
     * An event and its context.
     */
    EVENT_AND_CONTEXT(event, eventContext),

    /**
     * A rejection and the context of the rejected command.
     */
    REJECTION_AND_COMMAND_CONTEXT(rejection, commandContext),

    /**
     * A rejection and the rejected command.
     */
    REJECTION_AND_COMMAND(rejection, command),

    /**
     * A rejection, the rejected command, and its context.
     */
    REJECTION_COMMAND_AND_CONTEXT(rejection, command, commandContext),

    /**
     * An entity state declared with the `(entity)` option.
     */
    STATE(state),

    /**
     * An entity state declared with the `(entity)` option, and the context of the event
     * which changed the state.
     */
    STATE_AND_EVENT_CONTEXT(state, eventContext);

    /**
     * The rules for the parameters, in the order of the parameters.
     */
    public val params: List<ParamRule> = ImmutableList.copyOf(params)

    /**
     * Tells if the first parameter is a command.
     */
    public val firstIsCommand: Boolean
        get() = params.first().type == CommandMessage::class

    /**
     * Tells if the type of the first parameter must be an entity state declared
     * with the `(entity)` option.
     *
     * It is so if the first parameter is an entity state.
     */
    public val requiresEntityOption: Boolean
        get() = params.first().type == EntityState::class

    private val matchers: List<TypeMatcher> by lazy {
        this.params.map { it.matcher() }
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
}

private val command = implementing<CommandMessage>()
private val commandContext = exactly<CommandContext>()
private val event = implementing<EventMessage>()
private val eventContext = exactly<EventContext>()
private val rejection = implementing<RejectionMessage>()
private val state = implementing<EntityState<*>>()

/**
 * The rule for one parameter of a receptor.
 *
 * @property match How the parameter is matched against the [type].
 * @property type The type the parameter is matched against.
 */
@Immutable
public data class ParamRule(
    public val match: TypeMatch,
    public val type: KClass<*>
) {

    init {
        require(match != IMPLEMENTING || type.java.isInterface) {
            "`${type.qualifiedName}` must be an interface to be implemented."
        }
    }

    /**
     * Obtains the matcher which applies this rule to a class of a parameter.
     */
    internal fun matcher(): TypeMatcher = when (match) {
        IMPLEMENTING -> TypeMatcher.classImplementing(type.java)
        EXACTLY -> TypeMatcher.exactly(type.java)
    }

    /**
     * Creates the rules for the parameters of each kind of match.
     */
    internal companion object {

        /**
         * Creates the rule for a parameter of a class which implements the interface [T].
         */
        inline fun <reified T : Any> implementing(): ParamRule =
            ParamRule(IMPLEMENTING, T::class)

        /**
         * Creates the rule for a parameter of the class [T] itself.
         */
        inline fun <reified T : Any> exactly(): ParamRule = ParamRule(EXACTLY, T::class)
    }
}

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
