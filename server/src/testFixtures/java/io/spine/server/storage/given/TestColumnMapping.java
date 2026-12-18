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

package io.spine.server.storage.given;

import com.google.common.collect.ImmutableMap;
import com.google.protobuf.ByteString;
import com.google.protobuf.Message;
import io.spine.server.storage.AbstractColumnMapping;
import io.spine.server.storage.ColumnTypeMapping;
import io.spine.test.entity.TaskView;
import org.jspecify.annotations.Nullable;

/**
 * Defines a mapping where all types are mapped to a {@code String}.
 */
public final class TestColumnMapping extends AbstractColumnMapping<String> {

    public static final String CONVERTED_STRING = "123";
    public static final String CONVERTED_MESSAGE = "converted-message";
    public static final String NULL_VALUE = "the-null";

    @Override
    protected void setupCustomMapping(
            ImmutableMap.Builder<Class<?>, ColumnTypeMapping<?, ? extends String>> builder) {
        builder.put(TaskView.class, ofTaskView());
        builder.put(IntIdentifier.class, ofIntIdentifier());
    }

    @Override
    protected ColumnTypeMapping<String, String> ofString() {
        return str -> CONVERTED_STRING;
    }

    @Override
    protected ColumnTypeMapping<Integer, ? extends String> ofInteger() {
        return String::valueOf;
    }

    @Override
    protected ColumnTypeMapping<Long, ? extends String> ofLong() {
        throw unsupportedType(Long.class);
    }

    @Override
    protected ColumnTypeMapping<Float, ? extends String> ofFloat() {
        throw unsupportedType(Float.class);
    }

    @Override
    protected ColumnTypeMapping<Double, ? extends String> ofDouble() {
        throw unsupportedType(Double.class);
    }

    @Override
    protected ColumnTypeMapping<Boolean, ? extends String> ofBoolean() {
        throw unsupportedType(Boolean.class);
    }

    @Override
    protected ColumnTypeMapping<ByteString, ? extends String> ofByteString() {
        throw unsupportedType(ByteString.class);
    }

    @Override
    protected ColumnTypeMapping<Enum<?>, ? extends String> ofEnum() {
        throw unsupportedType(Enum.class);
    }

    @Override
    protected ColumnTypeMapping<Message, String> ofMessage() {
        return msg -> CONVERTED_MESSAGE;
    }

    @Override
    public ColumnTypeMapping<? extends @Nullable Object, ? extends String> ofNull() {
        return o -> NULL_VALUE;
    }

    private static ColumnTypeMapping<TaskView, String> ofTaskView() {
        return TaskView::getName;
    }

    @SuppressWarnings("UnnecessaryLambda")
    private static ColumnTypeMapping<IntIdentifier, String> ofIntIdentifier() {
        return id -> String.valueOf(id.getId());
    }
}
