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

import com.google.protobuf.ByteString;
import com.google.protobuf.Message;
import org.jspecify.annotations.Nullable;

import static io.spine.server.storage.ColumnTypeMapping.identity;

/**
 * A default column mapping that stores all values "as-is".
 *
 * <p>May be sufficient for in-memory storage implementations and storages that do manual
 * conversion of column values.
 */
public final class DefaultColumnMapping extends AbstractColumnMapping<Object> {

    public static final DefaultColumnMapping INSTANCE = new DefaultColumnMapping();

    /**
     * Prevents external construction so the class is accessed only through the {@link #INSTANCE}.
     */
    private DefaultColumnMapping() {
        super();
    }

    @Override
    protected ColumnTypeMapping<String, String> ofString() {
        return identity();
    }

    @Override
    protected ColumnTypeMapping<Integer, Integer> ofInteger() {
        return identity();
    }

    @Override
    protected ColumnTypeMapping<Long, Long> ofLong() {
        return identity();
    }

    @Override
    protected ColumnTypeMapping<Float, Float> ofFloat() {
        return identity();
    }

    @Override
    protected ColumnTypeMapping<Double, Double> ofDouble() {
        return identity();
    }

    @Override
    protected ColumnTypeMapping<Boolean, Boolean> ofBoolean() {
        return identity();
    }

    @Override
    protected ColumnTypeMapping<ByteString, ByteString> ofByteString() {
        return identity();
    }

    @Override
    protected ColumnTypeMapping<Enum<?>, Enum<?>> ofEnum() {
        return identity();
    }

    @Override
    protected ColumnTypeMapping<Message, Message> ofMessage() {
        return identity();
    }

    @Override
    public ColumnTypeMapping<? extends @Nullable Object, ? extends @Nullable Object> ofNull() {
        return o -> null;
    }
}
