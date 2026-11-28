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

package io.spine.testing.server.blackbox.probe;

import com.google.common.collect.ImmutableSet;
import io.spine.base.Identifier;
import io.spine.core.Subscribe;
import io.spine.server.event.AbstractEventSubscriber;
import io.spine.server.type.EventClass;
import io.spine.system.server.CannotDispatchDuplicateCommand;
import io.spine.system.server.CannotDispatchDuplicateEvent;
import io.spine.system.server.ConstraintViolated;
import io.spine.system.server.RoutingFailed;

/**
 * A subscriber for all the diagnostic events.
 *
 * <p>Logs all the received diagnostic events of the context in which it is installed,
 * with a meaningful message.
 */
final class DiagnosticLog
        extends AbstractEventSubscriber
        implements DiagnosticLogging {

    private static final DiagnosticLog instance = new DiagnosticLog();

    /**
     * Obtains the only instance of {@code DiagnosticLog}.
     */
    static DiagnosticLog instance() {
        return instance;
    }

    /**
     * Prevents direct instantiation.
     */
    private DiagnosticLog() {
        super();
    }

    /**
     * {@inheritDoc}
     *
     * <p>The log does not take the diagnostic events of other contexts. Otherwise, each
     * {@code BlackBox} of a test would log the diagnostics of every other one.
     */
    @Override
    public ImmutableSet<EventClass> externalEventClasses() {
        return EventClass.emptySet();
    }

    @Subscribe
    void on(ConstraintViolated event) {
        var entity = event.getEntity();
        var typeUrl = entity.getTypeUrl();
        var idAsString = Identifier.toString(entity.getId());
        log(event, "The state (type: `%s`) of the entity (ID: `%s`) is invalid.",
            typeUrl, idAsString);
    }

    @Subscribe
    void on(CannotDispatchDuplicateCommand event) {
        var command = event.getDuplicateCommand();
        log(event, "The command `%s` (ID: `%s`) should not be dispatched twice.",
            command.getTypeUrl(),
            command.asCommandId()
                   .getUuid());
    }

    @Subscribe
    void on(CannotDispatchDuplicateEvent event) {
        var duplicateEvent = event.getDuplicateEvent();
        log(event, "Event `%s` (ID: `%s`) should not be dispatched twice.",
            duplicateEvent.getTypeUrl(),
            duplicateEvent.asEventId()
                          .getValue());
    }

    @Subscribe
    void on(RoutingFailed event) {
        log(event, "The signal `%s` could not be routed to `%s`:%n%s%n",
            event.getHandledSignal()
                 .getTypeUrl(),
            event.getEntityType()
                 .getJavaClassName(),
            event.getError()
                 .getMessage());
    }

}
