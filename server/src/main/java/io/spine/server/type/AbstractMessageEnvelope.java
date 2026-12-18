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

package io.spine.server.type;

import com.google.protobuf.Message;

import java.util.Objects;

import static com.google.common.base.Preconditions.checkNotNull;
import static java.lang.String.format;

/**
 * Abstract base for classes implementing {@link MessageEnvelope}.
 *
 * @param <I> the class of the message ID
 * @param <T> the type of the object that wraps a message
 * @param <C> the type of the message context
 */
public abstract class AbstractMessageEnvelope<I extends Message, T, C extends Message>
        implements MessageEnvelope<I, T, C> {

    private final T object;

    protected AbstractMessageEnvelope(T object) {
        checkNotNull(object);
        this.object = object;
    }

    @Override
    public T outerObject() {
        return object;
    }

    @Override
    public int hashCode() {
        return Objects.hash(object);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof AbstractMessageEnvelope)) {
            return false;
        }
        var other = (AbstractMessageEnvelope<?, ?, ?>) obj;
        return Objects.equals(this.object, other.object);
    }

    @Override
    public String toString() {
        return format("%s(%s)", getClass().getSimpleName(), messageClass().typeName());
    }
}
