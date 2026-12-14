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

package io.spine.server.command;

import io.spine.core.AcceptsContracts;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a method as a command assignee.
 *
 * <p>A command assignee method <em>must</em>:
 * <ul>
 *     <li>be annotated with {@link Assign @Assign};
 *     <li>return an event message derived from {@link io.spine.base.EventMessage EventMessage}
 *         if there is only one event generated;
 *         <strong>or</strong> an {@code Iterable} of event messages for two or
 *         more events;
 *     <li>accept a command message derived from {@link io.spine.base.CommandMessage CommandMessage}
 *         as the first parameter.
 * </ul>
 *
 * <p>Like other message-handling methods, command assignees are designed to be called by
 * the framework only. Therefore, it is recommended to declare them package-private
 * (or {@code internal} in Kotlin). It discourages developers from calling these methods directly
 * from anywhere. It is also acceptable to use {@code protected} if the method overrides
 * a {@linkplain io.spine.core.ContractFor contract} of a superclass.
 *
 * <p>This level of access declares that a command assignee method is a part
 * of the Bounded Context-level API.
 *
 * <p>The annotation must be used directly, not via a Kotlin type alias, such as
 * {@code typealias OnCommand = Assign}. An alias may hide the annotation from
 * the compile-time checks of receptors, and it makes the receptor harder to recognize
 * in the code.
 *
 * <p>Only the receptors declared in a concrete handler class are called. So a method of
 * an abstract class or an interface cannot be annotated with {@code @Assign}, whether
 * the handler class overrides it or not. A supertype which fixes the signature of
 * the receptors of its subclasses marks the method with
 * {@link io.spine.core.ContractFor @ContractFor(handler = Assign.class)} instead, and
 * the subclasses annotate its overrides with {@code @Assign}.
 *
 * <h2>Accepted Parameters</h2>
 *
 * <p>The first parameter of the method always declares a type of the handled command.
 *
 * <p>The method <strong>may</strong> accept a {@link io.spine.core.CommandContext
 * CommandContext} as the second parameter, if handling of the command requires its context.
 *
 * <pre>
 *
 * {@literal @}Assign
 *  TaskCreated handle(CreateTask command) { ... }
 *
 * {@literal @}Assign
 *  TaskCompleted handle(CompleteTask command, CommandContext context) { ... }
 * </pre>
 *
 * <p>In case a command may be rejected, a corresponding {@code Throwable} should be declared:
 *
 * <pre>
 *
 * {@literal @}Assign
 *  TaskStarted handle(StartTask command) throws TaskAlreadyInProgress { ... }
 * </pre>
 *
 * <p>If the annotation is applied to a method that doesn't satisfy any of these requirements,
 * this method is not considered a command assignee and is <strong>not</strong> registered for
 * command dispatching.
 *
 * <h2>Returning Values</h2>
 *
 * <p>As a command is an imperative, it must lead to some outcome. Typically, a command results
 * in an emission of one or more events. Each of them must derive
 * from {@link io.spine.base.EventMessage EventMessage} in order to make the code less error-prone.
 *
 * <p>A command assignee method must return either
 * <ul>
 *
 *  <li>an event message:
 *  <pre>
 *
 * {@literal @}Assign
 *  TaskReassigned handle(ReassignTask command) { ... }
 *  </pre>
 *
 *
 *  <li>an {@code Iterable} of event messages:
 *  <pre>
 *
 * {@literal @}Assign
 * {@literal Iterable<TaskCompleted>} handle(CompleteProject event) { ... }
 *  </pre>
 *
 *
 *  <li>a {@link io.spine.server.tuple.Tuple tuple} of event messages; being similar
 *  to {@code Iterable}, tuples allow declaring the exact types of returning values, including
 *  {@code Optional} values:
 *  <pre>
 *
 * {@literal @}Assign
 * {@literal Pair<ProjectCreated, ProjectAssigned>} handle(CreateProject event) { ... }
 *
 * {@literal @}Assign
 * {@literal Pair<TaskCreated, Optional<TaskAssigned>>} handle(CreateTask event) { ... }
 *  </pre>
 *
 *
 *  <li>{@linkplain io.spine.server.tuple.Either one of} particular events:
 *  <pre>
 *
 * {@literal @}Assign
 * {@literal EitherOf2<TaskRemovedFromProject, TaskDeleted>} handle(RemoveTask command) { ... }
 *  </pre>
 * </ul>
 *
 * <h2>One Handler per Command</h2>
 *
 * <p>An application must have one and only one handler per command message class.
 * This includes {@linkplain io.spine.server.command.Command the case} of transforming an incoming
 * command into one or more commands that will be handled instead of the received one.
 *
 * <p>Declaring two methods that handle the same command class will result in a run-time error.
 *
 * @see io.spine.server.tuple.Tuple Returning Two or More Event Messages
 * @see io.spine.server.tuple.Either Returning One of Event Messages
 * @see io.spine.server.command.Command Transforming Commands
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@AcceptsContracts
public @interface Assign {
}
