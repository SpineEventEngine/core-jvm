/*
 * Copyright 2022, TeamDev. All rights reserved.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Redistribution and use in source and/or binary forms, with or without
 * modification, must retain the above copyright notice and the following
 * disclaimer.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS
 * "AS IS" AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT
 * LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR
 * A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT
 * OWNER OR CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL,
 * SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT
 * LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE,
 * DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY
 * THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE
 * OF THIS SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */

package io.spine.server.event.store;

import com.google.protobuf.Any;
import com.google.protobuf.Message;
import io.spine.base.Identifier;
import io.spine.server.event.EventFilter;
import io.spine.test.event.ProjectCreated;
import io.spine.test.event.TaskAdded;
import io.spine.type.TypeName;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static io.spine.base.Time.currentTime;
import static io.spine.protobuf.AnyPacker.TYPE_URL_SEPARATOR;
import static io.spine.server.event.given.EventStoreTestEnv.taskAdded;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("`MatchFilter` should")
class MatchFilterTest {

    @Test
    @DisplayName("not allow `null` events to pass")
    void notAllowNullEvents() {
        var filter = new MatchFilter(EventFilter.getDefaultInstance());
        assertFalse(filter.test(null));
    }

    @Test
    @DisplayName("accept an event of the type named in the filter")
    void acceptEventOfType() {
        var filter = new MatchFilter(filterFor(typeNameOf(TaskAdded.class)));
        assertTrue(filter.test(taskAdded(currentTime())));
    }

    @Test
    @DisplayName("reject an event of another type")
    void rejectEventOfAnotherType() {
        var filter = new MatchFilter(filterFor(typeNameOf(ProjectCreated.class)));
        assertFalse(filter.test(taskAdded(currentTime())));
    }

    @Test
    @DisplayName("ignore the whitespace around the type name")
    void trimTypeName() {
        var filter = new MatchFilter(filterFor("  " + typeNameOf(TaskAdded.class) + " "));
        assertTrue(filter.test(taskAdded(currentTime())));
    }

    @Test
    @DisplayName("accept an event of any type if the type name is blank")
    void acceptAnyTypeForBlankName() {
        var filter = new MatchFilter(filterFor("  "));
        assertTrue(filter.test(taskAdded(currentTime())));
    }

    @Test
    @DisplayName("reject an event if the type name is unknown")
    void rejectForUnknownTypeName() {
        var filter = new MatchFilter(filterFor("spine.test.event.NoSuchEvent"));
        assertFalse(filter.test(taskAdded(currentTime())));
    }

    @Test
    @DisplayName("accept an event whatever the prefix of its type URL")
    void ignoreTypeUrlPrefix() {
        var event = taskAdded(currentTime());
        var message = event.getMessage();
        var repacked = message.toBuilder()
                .setTypeUrl("type.googleapis.com" + TYPE_URL_SEPARATOR
                                    + TypeName.ofEnclosed(message).value())
                .build();
        var withAnotherPrefix = event.toBuilder()
                .setMessage(repacked)
                .build();
        var filter = new MatchFilter(filterFor(typeNameOf(TaskAdded.class)));

        assertTrue(filter.test(withAnotherPrefix));
    }

    @Test
    @DisplayName("accept an event of the given aggregate, whatever the prefix of the ID type URL")
    void ignoreAggregateIdPrefix() {
        var event = taskAdded(currentTime());
        var producer = event.getContext().getProducerId();
        var repacked = producer.toBuilder()
                .setTypeUrl("type.googleapis.com" + TYPE_URL_SEPARATOR
                                    + TypeName.ofEnclosed(producer).value())
                .build();
        var ofProducer = new MatchFilter(filterFor(repacked));
        var ofAnother = new MatchFilter(filterFor(Identifier.pack("another-aggregate")));

        assertTrue(ofProducer.test(event));
        assertFalse(ofAnother.test(event));
    }

    private static String typeNameOf(Class<? extends Message> type) {
        return TypeName.of(type).value();
    }

    private static EventFilter filterFor(String eventType) {
        return EventFilter.newBuilder()
                .setEventType(eventType)
                .build();
    }

    private static EventFilter filterFor(Any aggregateId) {
        return EventFilter.newBuilder()
                .addAggregateId(aggregateId)
                .build();
    }
}
