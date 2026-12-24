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

package io.spine.server.event;

import com.google.protobuf.Any;
import io.spine.base.EventMessage;
import io.spine.core.ActorContext;
import io.spine.core.Event;
import io.spine.core.Version;
import io.spine.server.type.MessageEnvelope;
import io.spine.validation.ValidationException;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.server.event.EventOrigin.fromAnotherMessage;
import static io.spine.validation.Validate.check;

/**
 * Produces events.
 */
public class EventFactory extends EventFactoryBase {

    protected EventFactory(EventOrigin origin, Any producerId) {
        super(origin, producerId);
    }

    /**
     * Creates a new event factory for producing events in response to the passed message.
     *
     * @param origin
     *         the message in response to which events will be generated
     * @param producerId
     *         the ID of the entity producing the events
     * @return new event factory
     */
    public static EventFactory on(MessageEnvelope<?, ?, ?> origin, Any producerId) {
        checkNotNull(origin);
        checkNotNull(producerId);
        var eventOrigin = fromAnotherMessage(origin);
        return new EventFactory(eventOrigin, producerId);
    }

    /**
     * Creates a new event factory for producing events to be imported into a Bounded Context.
     *
     * @param actorContext
     *         the description of the actor who imports the events
     * @param producerId
     *         the ID of the system which produced the events
     * @return new event factory
     */
    public static EventFactory forImport(ActorContext actorContext, Any producerId) {
        checkNotNull(actorContext);
        checkNotNull(producerId);
        check(actorContext);

        var origin = EventOrigin.forImport(actorContext);
        return new EventFactory(origin, producerId);
    }

    /**
     * Creates an event for the passed event message.
     *
     * <p>The message passed is validated according to the constraints set in its Protobuf
     * definition. If the message is invalid, an {@linkplain ValidationException
     * exception} is thrown.
     *
     * @param msg
     *         the event message
     * @param version
     *         the version of the entity which produces the event, or
     *         {@code null} if the version information is not available
     * @throws ValidationException
     *         if the passed message does not satisfy the validation constraints
     * @see #createEvent(EventMessage)
     */
    public Event createEvent(EventMessage msg, Version version)
            throws ValidationException {
        var context = createContext(version);
        return assemble(msg, context);
    }

    /**
     * Creates an event without version information.
     *
     * @throws ValidationException
     *         if the passed message does not satisfy the validation constraints
     * @see #createEvent(EventMessage, Version)
     */
    public Event createEvent(EventMessage msg) throws ValidationException {
        var context = createContext(null);
        return assemble(msg, context);
    }
}
