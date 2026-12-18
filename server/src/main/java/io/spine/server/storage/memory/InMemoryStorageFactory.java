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

package io.spine.server.storage.memory;

import com.google.protobuf.Message;
import io.spine.server.ContextSpec;
import io.spine.server.storage.RecordSpec;
import io.spine.server.storage.StorageFactory;
import io.spine.server.storage.StorageGroup;
import org.jspecify.annotations.Nullable;

/**
 * A factory for in-memory storages.
 */
public final class InMemoryStorageFactory implements StorageFactory {

    private boolean closed = false;

    /**
     * Creates a new instance of the factory that would serve the specified context.
     *
     * @return a new instance of the factory
     */
    public static InMemoryStorageFactory newInstance() {
        return new InMemoryStorageFactory();
    }

    private InMemoryStorageFactory() {
    }

    @Override
    public <I, M extends Message> InMemoryRecordStorage<I, M>
    createRecordStorage(ContextSpec context,
                        RecordSpec<I, M> spec, @Nullable StorageGroup group) {
        // Each in-memory storage is isolated per instance, so the group,
        // which only tells apart the storages sharing a physical backend,
        // makes no difference here.
        return new InMemoryRecordStorage<>(context, spec);
    }

    @Override
    public boolean isOpen() {
        return !closed;
    }

    @Override
    public void close() {
        closed = true;
    }
}
