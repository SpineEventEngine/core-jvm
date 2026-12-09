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

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableSet;
import com.google.errorprone.annotations.concurrent.LazyInit;
import io.spine.core.Command;
import io.spine.core.Event;
import io.spine.core.Version;
import io.spine.core.Versions;
import io.spine.logging.WithLogging;
import io.spine.server.BoundedContext;
import io.spine.server.command.model.CommanderClass;
import io.spine.server.commandbus.CommandBus;
import io.spine.server.dispatch.DispatchOutcome;
import io.spine.server.dispatch.DispatchOutcomeHandler;
import io.spine.server.event.EventDispatcherDelegate;
import io.spine.server.event.EventReceiver;
import io.spine.server.model.Receptors;
import io.spine.server.type.CommandClass;
import io.spine.server.type.CommandEnvelope;
import io.spine.server.type.EventClass;
import io.spine.server.type.EventEnvelope;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;

import java.util.List;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.grpc.StreamObservers.noOpObserver;
import static io.spine.server.command.model.CommanderClass.asCommanderClass;
import static io.spine.server.dispatch.DispatchOutcomes.ignored;

/**
 * The abstract base for classes that generate commands in response to incoming messages.
 *
 * <p>Examples of use case scenarios:
 * <ul>
 *     <li>Converting a command into another (e.g. because of command API changes).
 *     <li>Splitting a command that holds data for several aggregates into several commands,
 *     one for each aggregate.
 *     <li>Issuing a command in response to an event.
 *     <li>Posting a command to handle a rejection using a command posted on behalf of another user.
 * </ul>
 *
 * @see io.spine.server.command.Command @Command
 */
@Receptors(io.spine.server.command.Command.class)
public abstract class AbstractCommander
        extends AbstractCommandDispatcher
        implements CommandReceiver, EventReceiver, CommandProducer, EventDispatcherDelegate,
                   WithLogging {

    private final CommanderClass<?> thisClass = asCommanderClass(getClass());
    @LazyInit
    private @MonotonicNonNull CommandBus commandBus;

    @Override
    public void registerWith(BoundedContext context) {
        super.registerWith(context);
        commandBus = context.commandBus();
    }

    private CommandBus commandBus() {
        return checkNotNull(commandBus, "`%s` does not have `CommandBus` assigned.", this);
    }

    @Override
    public final ImmutableSet<CommandClass> messageClasses() {
        return thisClass.commands();
    }

    @Override
    public DispatchOutcome dispatch(CommandEnvelope command) {
        var method = thisClass.receptorOf(command);
        var outcome = method.invoke(this, command);
        DispatchOutcomeHandler
                .from(outcome)
                .onCommands(this::postCommands)
                .onRejection(this::postRejection)
                .onError(error -> onError(command, error))
                .handle();
        return outcome;
    }

    @Override
    public final ImmutableSet<EventClass> events() {
        return thisClass.events();
    }

    @Override
    public DispatchOutcome dispatchEvent(EventEnvelope event) {
        var method = thisClass.commanderOn(event);
        DispatchOutcome outcome;
        if (method.isPresent()) {
            outcome = method.get()
                            .invoke(this, event);
            DispatchOutcomeHandler
                    .from(outcome)
                    .onCommands(this::postCommands)
                    .onError(error -> onError(event, error))
                    .handle();
        } else {
            outcome = ignored(thisClass, event);
            logger().atDebug().log(() -> outcome.getIgnored().getReason());
        }
        return outcome;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Always returns a version with number {@code 0} and the current time.
     */
    @Override
    public final Version version() {
        return Versions.zero();
    }

    /**
     * Obtains the {@link DoNothing} command message.
     *
     * <p>A commanding method that reacts to an event or a rejection returns this command if
     * there is no value for the domain to produce an actual command in response. A method that
     * substitutes a command cannot return it, as it must produce another command.
     *
     * <p>This command is never posted.
     *
     * @return the default instance of {@link DoNothing}
     */
    protected final DoNothing doNothing() {
        return DoNothing.getDefaultInstance();
    }

    private void postCommands(List<Command> commands) {
        commandBus().post(commands, noOpObserver());
    }

    private void postRejection(Event rejectionEvent) {
        var events = ImmutableList.of(rejectionEvent);
        postEvents(events);
    }
}
