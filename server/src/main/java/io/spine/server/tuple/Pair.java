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

import com.google.errorprone.annotations.CanIgnoreReturnValue;
import com.google.protobuf.Message;
import io.spine.server.tuple.Element.AValue;
import io.spine.server.tuple.Element.BValue;
import org.jspecify.annotations.Nullable;

import java.io.Serial;
import java.util.Optional;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.server.tuple.Element.value;
import static java.util.Optional.ofNullable;

/**
 * A tuple with two elements.
 *
 * <p>The first element must be a non-default {@link Message}
 * and not {@link com.google.protobuf.Empty Empty}.
 *
 * <p>The second element can be {@code Message}, {@link java.util.Optional Optional} or
 * {@link Either}.
 *
 * @param <A>
 *         the type of the first element
 * @param <B>
 *         the type of the second element
 */
public final class Pair<A extends Message, B>
        extends Tuple
        implements AValue<A>, BValue<B> {

    @Serial
    private static final long serialVersionUID = 0L;

    private Pair(A a, B b) {
        super(a, b);
    }

    /**
     * Creates a new pair of values.
     */
    public static <A extends Message, B extends Message> Pair<A, B> of(A a, B b) {
        var safeA = checkNotNullOrEmpty(a);
        var safeB = checkNotNullOrEmpty(b);
        var result = new Pair<>(safeA, safeB);
        return result;
    }

    /**
     * Creates a pair with optionally present second value.
     *
     * @see #withOptional(Message, Optional)
     */
    public static <A extends Message, B extends Message>
    Pair<A, Optional<B>> withNullable(A a, @Nullable B b) {
        checkNotNullOrEmpty(a);
        checkNotEmpty(b);
        var result = new Pair<>(a, ofNullable(b));
        return result;
    }

    /**
     * Creates a pair with optionally present second value.
     *
     * @see #withNullable(Message, Message)
     * @apiNote This method treats a special case of construction using already available
     *         instance of {@code Optional}. This avoids unwrapping of {@code Optional} which would
     *         have been required for passing an optional value to
     *         {@link #withNullable(Message, Message)}.
     */
    public static <A extends Message, B extends Message>
    Pair<A, Optional<B>> withOptional(
            A a,
            @SuppressWarnings("OptionalUsedAsFieldOrParameterType") /* see @apiNote */ Optional<B> b
    ) {
        checkNotNullOrEmpty(a);
        checkNotNull(b);
        var result = new Pair<>(a, b);
        return result;
    }

    /**
     * Creates a pair with the second element of a type descending from {@link Either}.
     */
    public static <A extends Message, B extends Either> Pair<A, B> withEither(A a, B b) {
        checkNotNullOrEmpty(a);
        checkNotNull(b);
        var result = new Pair<>(a, b);
        return result;
    }

    @Override
    public A getA() {
        return value(this, IndexOf.A);
    }

    /**
     * Tells whether the first element of the tuple is set.
     *
     * <p>Always returns {@code true}.
     */
    @Override
    public boolean hasA() {
        return true;
    }

    @Override
    public B getB() {
        return value(this, IndexOf.B);
    }

    @Override
    public boolean hasB() {
        var value = getB();
        return isOptionalPresent(value);
    }

    @CanIgnoreReturnValue
    private static <M extends Message> M checkNotNullOrEmpty(M value) {
        return checkNotNullOrEmpty(Pair.class, value);
    }

    @CanIgnoreReturnValue
    private static <M extends Message> @Nullable M checkNotEmpty(@Nullable M value) {
        return checkNotEmpty(Pair.class, value);
    }
}
