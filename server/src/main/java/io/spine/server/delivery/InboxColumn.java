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

package io.spine.server.delivery;

import com.google.protobuf.Timestamp;
import io.spine.annotation.SPI;
import io.spine.query.Columns;
import io.spine.query.RecordColumn;
import io.spine.query.RecordColumns;

import static io.spine.query.RecordColumn.create;

/**
 * Columns stored along with each {@link InboxMessage}.
 */
@RecordColumns(ofType = InboxMessage.class)
@SuppressWarnings(
        {"DuplicateStringLiteralInspection",  /* Column names may repeat across records. */
                "BadImport"})                 /* `create` looks fine in this context. */
@SPI
public final class InboxColumn {

    /**
     * Stores the identifier of the signal packed into this inbox message.
     */
    public static final RecordColumn<InboxMessage, InboxSignalId>
            signal_id = create("signal_id", InboxSignalId.class, InboxMessage::getSignalId);

    /**
     * Stores the identifier of the parent inbox.
     */
    public static final RecordColumn<InboxMessage, InboxId>
            inbox_id = create("inbox_id", InboxId.class, InboxMessage::getInboxId);

    /**
     * Stores the index of the shard in which this inbox message resides.
     */
    public static final RecordColumn<InboxMessage, ShardIndex>
            inbox_shard = create("inbox_shard", ShardIndex.class, InboxMessage::shardIndex);

    /**
     * Stores {@code true} if this inbox message hold an event; stores {@code false} otherwise.
     */
    public static final RecordColumn<InboxMessage, Boolean>
            is_event = create("is_event", Boolean.class, InboxMessage::hasEvent);

    /**
     * Stores {@code true} if this inbox message hold a command; stores {@code false} otherwise.
     */
    public static final RecordColumn<InboxMessage, Boolean>
            is_command = create("is_command", Boolean.class, InboxMessage::hasCommand);

    /**
     * Stores the label of this inbox message.
     */
    public static final RecordColumn<InboxMessage, InboxLabel>
            label = create("label", InboxLabel.class, InboxMessage::getLabel);

    /**
     * Stores the status of the delivery for this inbox message.
     */
    public static final RecordColumn<InboxMessage, InboxMessageStatus>
            status = create("status", InboxMessageStatus.class, InboxMessage::getStatus);

    /**
     * Stores the time when the inbox message has been received and placed into the inbox.
     */
    public static final RecordColumn<InboxMessage, Timestamp>
            received_at = create("received_at", Timestamp.class, InboxMessage::getWhenReceived);

    /**
     * Stores the version of the inbox message.
     */
    public static final RecordColumn<InboxMessage, Integer>
            version = create("version", Integer.class, InboxMessage::getVersion);

    /**
     * Prevents this type from instantiation.
     *
     * <p>This class exists exclusively as a container of the column definitions. Thus it isn't
     * expected to be instantiated at all. See the {@link RecordColumns} docs for more details on
     * this approach.
     */
    private InboxColumn() {
    }

    /**
     * Returns all the column definitions.
     */
    public static Columns<InboxMessage> definitions() {
        return Columns.of(signal_id, inbox_id, inbox_shard, is_event,
                          is_command, label, status, received_at, version);
    }
}
