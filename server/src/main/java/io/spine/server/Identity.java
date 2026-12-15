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

package io.spine.server;

import com.google.protobuf.Any;
import com.google.protobuf.Empty;
import io.spine.annotation.Internal;
import io.spine.base.Identifier;
import io.spine.core.MessageId;
import io.spine.type.TypeName;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.util.Preconditions2.checkNotEmptyOrBlank;

/**
 * Utilities for exposing identity of a server-side object as {@link io.spine.core.MessageId}s.
 */
@Internal
public final class Identity {

    private static final TypeName EMPTY_TYPE = TypeName.of(Empty.class);

    /** Prevents instantiation of this utility class. */
    private Identity() {
    }

    /**
     * Creates the ID that has only the passed value.
     *
     * <p>The returned ID does not contain the type information.
     */
    public static MessageId byString(String value) {
        checkNotEmptyOrBlank(value);
        var producer = Identifier.pack(value);
        return ofProducer(producer);
    }

    /**
     * Creates the ID that has only fully qualified name of the passed class.
     *
     * <p>The returned ID does not contain the type information.
     */
    public static MessageId ofSingleton(Class<?> singletonClass) {
        checkNotNull(singletonClass);
        return byString(singletonClass.getName());
    }

    /**
     * Creates the identity by the passed producer ID.
     *
     * <p>The returned ID does not contain the type information.
     */
    public static MessageId ofProducer(Any producerId) {
        checkNotNull(producerId);
        return MessageId
                .newBuilder()
                .setId(producerId)
                .setTypeName(EMPTY_TYPE.value())
                .build();
    }

    /**
     * Creates the identity of the entity state by its ID and type.
     */
    public static MessageId ofEntity(Object entityId, TypeName entityType) {
        checkNotNull(entityId);
        checkNotNull(entityType);
        return MessageId
                .newBuilder()
                .setId(Identifier.pack(entityId))
                .setTypeName(entityType.value())
                .build();
    }
}
