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
import io.spine.query.RecordQuery;
import io.spine.server.ContextSpec;

import java.util.Iterator;

/**
 * A record storage made suitable for testing the {@link MessageStorage} API by
 * exposing the methods originally designed as {@code protected} to {@code public}.
 *
 * @param <I>
 *         the type of record identifiers
 * @param <M>
 *         the type of stored {@code Message} records
 */
public abstract class RecordStorageUnderTest<I, M extends Message>
        extends MessageStorage<I, M> {

    /**
     * Creates a new instance.
     *
     * @param context
     *         a specification of Bounded Context in which the created storage is used
     * @param delegate
     *         the record storage to delegate the execution to
     */
    protected RecordStorageUnderTest(ContextSpec context, RecordStorage<I, M> delegate) {
        super(context, delegate);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Overrides to expose this method as a part of {@code public} API.
     */
    @Override
    public void writeBatch(Iterable<M> messages) {
        super.writeBatch(messages);
    }

    /**
     * {@inheritDoc}
     *
     * <p>Overrides to expose this method as a part of {@code public} API.
     */
    @Override
    public Iterator<M> readAll() {
        return super.readAll();
    }

    /**
     * {@inheritDoc}
     *
     * <p>Overrides to expose this method as a part of {@code public} API.
     */
    @Override
    public Iterator<M> readAll(RecordQuery<I, M> query) {
        return super.readAll(query);
    }
}
