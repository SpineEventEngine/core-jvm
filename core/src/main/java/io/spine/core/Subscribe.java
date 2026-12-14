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

package io.spine.core;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

/**
 * Marks a method as a subscriber for the output of a command such as events,
 * rejections, or entity state updates.
 *
 * <h2>Subscribing to Events</h2>
 *
 * <p>An event subscriber method:
 * <ul>
 *     <li>is annotated with {@link Subscribe};
 *     <li>returns {@code void};
 *     <li>accepts an event derived from {@link io.spine.base.EventMessage EventMessage}
 *          as the first parameter;
 *     <li>(optional) accepts an {@link io.spine.core.EventContext EventContext}
 *          as the second parameter.
 * </ul>
 *
 * <h2>Subscribing to Rejections</h2>
 *
 * <p>A rejection subscriber method:
 * <ul>
 *     <li>is annotated with {@link Subscribe};
 *     <li>returns {@code void};
 *     <li>accepts a rejection message derived from {@link io.spine.base.RejectionMessage
 *         RejectionMessage} as the first parameter;
 *     <li>(optional) accepts a command derived from {@link io.spine.base.CommandMessage
 *         CommandMessage} as the second parameter;
 *     <li>(optional) accepts an {@link io.spine.core.CommandContext CommandContext}
 *          as the second or the third parameter.
 * </ul>
 *
 * <p>Therefore, if the subscriber method specifies both the command message and
 * the command context, it must have the parameters exactly in that order, i.e.
 * {@code (RejectionMessage, CommandMessage, CommandContext)}.
 * Otherwise, an exception may be thrown at runtime.
 *
 * <p>The type of the command argument, if specified, acts as a filter, i.e.,
 * the subscriber receives the rejection if:
 * <ul>
 *     <li>the rejection type matches the first argument type;
 *     <li>the command, whose processing caused the rejection, has the same type as
 *         the command message argument if it is present;
 *     <li>if the command message argument is absent, any rejection of a matching type
 *         is received by the subscriber.
 * </ul>
 *
 * <h2>Subscribing to Entity State Updates</h2>
 *
 * <p>An entity state subscriber method takes the updates of the state from the Bounded Context
 * that serves the entity, whichever context it is. Such a method:
 * <ul>
 *     <li>is annotated with {@link Subscribe};
 *     <li>returns {@code void};
 *     <li>accepts an entity state message marked with the {@code (entity)} option as
 *         the only parameter.
 * </ul>
 *
 * <p>If the annotation is applied to a method that doesn't satisfy any of these requirements,
 * this method is not considered a subscriber and is not registered for the command output delivery.
 *
 * <p>Event subscriber methods are designed to be called by the framework only.
 * Therefore, it is recommended to declare them package-private (or {@code internal} in Kotlin).
 * It discourages developers from calling these methods directly from anywhere.
 * It is also acceptable to use {@code protected} if the method overrides
 * a {@linkplain io.spine.core.ContractFor contract} of a superclass.
 *
 * <p>This level of access declares that a subscriber method is a part
 * of the Bounded Context-level API.
 *
 * <p>The annotation must be used directly, not via a Kotlin type alias, such as
 * {@code typealias Listen = Subscribe}. An alias may hide the annotation from
 * the compile-time checks of receptors, and it makes the receptor harder to recognize
 * in the code.
 *
 * <p>Only the receptors declared in a concrete handler class are called. So a method of
 * an abstract class or an interface cannot be annotated with {@code @Subscribe}, whether
 * the handler class overrides it or not. A supertype which fixes the signature of
 * the receptors of its subclasses marks the method with
 * {@link io.spine.core.ContractFor @ContractFor(handler = Subscribe.class)} instead, and
 * the subclasses annotate its overrides with {@code @Subscribe}.
 *
 * <p>When subscribing to events, {@linkplain Where field filtering} is supported.
 */
@Retention(RUNTIME)
@Target(METHOD)
@Documented
@AcceptsFilters
@AcceptsContracts
public @interface Subscribe {
}
