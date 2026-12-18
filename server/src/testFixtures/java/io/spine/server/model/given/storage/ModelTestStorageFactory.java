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

package io.spine.server.model.given.storage;

import com.google.protobuf.Message;
import io.spine.server.ContextSpec;
import io.spine.server.delivery.InboxMessage;
import io.spine.server.storage.RecordSpec;
import io.spine.server.storage.RecordStorage;
import io.spine.server.storage.StorageFactory;
import io.spine.server.storage.StorageGroup;
import org.jspecify.annotations.Nullable;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * A {@link StorageFactory} that configures the inbox storage
 * to {@linkplain NeverForgettingStorage persist} every record even after
 * {@code delete(..)} is called.
 */
public final class ModelTestStorageFactory implements StorageFactory {

    private final StorageFactory delegate;

    public ModelTestStorageFactory(StorageFactory delegate) {
        this.delegate = checkNotNull(delegate);
    }

    @Override
    public <I, R extends Message> RecordStorage<I, R> createRecordStorage(
            ContextSpec context,
            RecordSpec<I, R> recordSpec, @Nullable StorageGroup group
    ) {
        var storage = delegate.createRecordStorage(context, recordSpec, group);
        if (recordSpec.recordType().equals(InboxMessage.class)) {
            return new NeverForgettingStorage<>(context, storage);
        }
        return storage;
    }

    @Override
    public boolean isOpen() {
        return delegate.isOpen();
    }

    @Override
    public void close() {
        delegate.close();
    }
}
