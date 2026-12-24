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

package io.spine.server.storage;

import com.google.protobuf.Message;
import io.spine.server.ContextSpec;

import static com.google.common.collect.Streams.stream;
import static java.util.stream.Collectors.toList;

/**
 * A storage that allows persisting the {@link Message}s as storage records.
 *
 * <p>The {@linkplain #recordSpec() record specification} is used to determine the record identifier
 * and the columns.
 *
 * <p>To persist the {@link io.spine.server.entity.Entity Entity} data,
 * see {@link io.spine.server.entity.storage.EntityRecordStorage EntityRecordStorage}, which
 * uses not only the {@code Entity} state, but the {@code Entity} lifecycle attributes to prepare
 * the storage record.
 *
 * @param <I>
 *         the type of the record identifiers
 * @param <M>
 *         the type of the message records
 * @implNote This storage delegates all the operations to the underlying
 *         {@link RecordStorage}, which is configured according to the record specification
 *         for the persisted {@code Message}s
 * @see io.spine.server.entity.storage.EntityRecordStorage EntityRecordStorage
 */
public abstract class MessageStorage<I, M extends Message> extends DelegatingRecordStorage<I, M> {

    /**
     * Creates a new instance.
     *
     * @param context
     *         a specification of Bounded Context in which the created storage is used
     * @param delegate
     *         the instance of storage to delegate all operations to
     */
    protected MessageStorage(ContextSpec context, RecordStorage<I, M> delegate) {
        super(context, delegate);
    }

    /**
     * Writes the message to the storage.
     *
     * <p>The identifier and the columns for the written record are extracted via
     * the {@linkplain #recordSpec() record specification}.
     *
     * @param message
     *         the message to write
     * @throws IllegalStateException
     *         if the storage is already closed
     */
    protected void write(M message) {
        var withCols = toRecord(message);
        write(withCols);
    }

    /**
     * Writes the given message under the given identifier.
     *
     * <p>The columns are extracted using the {@linkplain #recordSpec() record specification}.
     *
     * <p>The identifier for the written record is determined by the passed {@code id} value,
     * while the ID value provided by the record specification is ignored.
     *
     * @param id
     *         the identifier to use for the written record
     * @param message
     *         the message to write
     * @throws IllegalStateException
     *         if the storage is already closed
     */
    @Override
    public synchronized void write(I id, M message) {
        var record = RecordWithColumns.create(id, message, recordSpec());
        write(record);
    }

    /**
     * Writes the batch of messages to the storage.
     *
     * <p>The identifier and the columns for the written records are extracted via
     * the {@linkplain #recordSpec() record specification}.
     *
     * @param messages
     *         the batch of the messages to write
     * @throws IllegalStateException
     *         if the storage is already closed
     */
    protected void writeBatch(Iterable<M> messages) {
        var records = stream(messages).map(this::toRecord)
                                      .collect(toList());
        writeAll(records);
    }

    /**
     * Extracts the identifier and the columns from the given message, creating
     * a new {@code RecordWithColumns}.
     */
    private RecordWithColumns<I, M> toRecord(M message) {
        return RecordWithColumns.create(message, recordSpec());
    }
}
