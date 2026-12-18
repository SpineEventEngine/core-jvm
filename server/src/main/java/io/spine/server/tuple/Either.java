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

package io.spine.server.tuple;

import com.google.protobuf.Message;

import java.io.Serial;
import java.io.Serializable;
import java.util.Collections;
import java.util.Iterator;
import java.util.Objects;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static java.lang.String.format;

/**
 * Abstract base for values that can be one of the possible types.
 */
public abstract class Either implements Iterable<Message>, Serializable {

    @Serial
    private static final long serialVersionUID = 0L;

    private final Message value;
    private final int index;

    protected Either(Message value, int index) {
        this.value = checkNotNull(value);
        checkArgument(index >= 0, "Index must be greater or equal zero");
        this.index = index;
    }

    /**
     * Obtains the stored value.
     */
    protected final Message value() {
        return value;
    }

    /**
     * Obtains a zero-based index of the value.
     */
    protected final int index() {
        return index;
    }

    /**
     * Obtains the value of the element by its index and casts it to the type {@code <T>}.
     */
    @SuppressWarnings("TypeParameterUnusedInFormals") // We save on casts, internally.
    static <T> T get(Either either, IndexOf index) {
        var requestedIdx = index.value();
        if (requestedIdx != either.index()) {
            var errMsg =
                    format("`Either` instance has value of a different type than requested. " +
                                   "Value index in `Either` is %d. Requested index: %d",
                           either.index(), requestedIdx);
            throw new IllegalStateException(errMsg);
        }

        @SuppressWarnings("unchecked") // It's the caller's responsibility to ensure a correct type.
        var result = (T) either.value();
        return result;

    }

    @Override
    public final int hashCode() {
        return Objects.hash(value, index);
    }

    @Override
    public final boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Either other)) {
            return false;
        }
        return Objects.equals(this.value, other.value)
                && (this.index == other.index);
    }

    @Override
    public final Iterator<Message> iterator() {
        var singleton = Collections.singleton(value);
        return singleton.iterator();
    }
}
