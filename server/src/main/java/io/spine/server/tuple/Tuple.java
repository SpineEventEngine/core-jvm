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

import com.google.common.collect.ImmutableList;
import com.google.common.collect.UnmodifiableIterator;
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import com.google.protobuf.Empty;
import com.google.protobuf.Message;
import org.jspecify.annotations.Nullable;

import java.io.Serial;
import java.io.Serializable;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.util.Exceptions.newIllegalArgumentException;

/**
 * Abstract base for tuple classes.
 */
public abstract class Tuple implements Iterable<Message>, Serializable {

    @Serial
    private static final long serialVersionUID = 0L;

    /**
     * Immutable list of tuple values.
     *
     * <p>Other entries can be either {@link Message} or {@link Optional}.
     */
    private final List<Element> values;

    /**
     * Creates a new instance with the passed values.
     */
    protected Tuple(Object... values) {
        super();

        ImmutableList.Builder<Element> builder = ImmutableList.builder();
        for (var value : values) {
            checkNotNull(value);
            var element = new Element(value);
            builder.add(element);
        }

        this.values = builder.build();
    }

    /**
     * Ensures that the passed message is not an instance of {@link Empty}.
     *
     * @return the passed value
     * @throws IllegalArgumentException if the passed value is {@link Empty}
     */
    @CanIgnoreReturnValue
    static <M extends Message, T extends Tuple>
    @Nullable M checkNotEmpty(Class<T> checkingClass, @Nullable M value) {
        if (value == null) {
            return null;
        }
        var isEmpty = value instanceof Empty;
        if (isEmpty) {
            var shortClassName = checkingClass.getSimpleName();
            throw newIllegalArgumentException(
                    "`%s` cannot have `Empty` elements. Use `Optional` instead",
                    shortClassName);
        }
        return value;
    }

    @CanIgnoreReturnValue
    @SuppressWarnings("ConstantConditions") /* `checkNotNull` is used by design. */
    static <M extends Message, T extends Tuple>
    M checkNotNullOrEmpty(Class<T> checkingClass, M value) {
        var result = checkNotEmpty(checkingClass, value);
        checkNotNull(result);
        return result;
    }

    @SafeVarargs
    static <M extends Message, T extends Tuple>
    void checkAllNotNullOrEmpty(Class<T> checkingClass, M... values) {
        for (var value : values) {
            checkNotNullOrEmpty(checkingClass, value);
        }
    }

    @SafeVarargs
    static <M extends Message, T extends Tuple>
    void checkAllNotEmpty(Class<T> checkingClass, M... values) {
        for (var value : values) {
            checkNotEmpty(checkingClass, value);
        }
    }

    @Override
    public final Iterator<Message> iterator() {
        Iterator<Message> result = new ExtractingIterator(values);
        return result;
    }

    /**
     * Obtains a value at the specified index.
     *
     * @param index a zero-based index value
     * @return the value at the index
     * @throws IndexOutOfBoundsException if the index is out of range
     */
    protected final Object get(int index) {
        var element = values.get(index);
        var result = element.value();
        return result;
    }

    @Override
    public final int hashCode() {
        return Objects.hash(values);
    }

    @Override
    public final boolean equals(Object obj) {
        return (this == obj) ||
                ((obj instanceof Tuple other) &&
                        Objects.equals(this.values, other.values));
    }

    /**
     * If the passed {@code value} is an {@code Optional}, tells if its value is present.
     *
     * <p>Otherwise, returns {@code true}.
     */
    static boolean isOptionalPresent(Object value) {
        checkNotNull(value);
        return !(value instanceof Optional<?> asOptional)
                || asOptional.isPresent();
    }

    /**
     * Traverses through elements obtaining a message value from them.
     */
    private static final class ExtractingIterator extends UnmodifiableIterator<Message> {

        private final Iterator<Element> source;

        private ExtractingIterator(Iterable<Element> source) {
            super();
            this.source = source.iterator();
        }

        @Override
        public boolean hasNext() {
            return source.hasNext();
        }

        @Override
        public Message next() {
            var next = source.next();
            var result = next.toMessage();
            return result;
        }
    }
}
