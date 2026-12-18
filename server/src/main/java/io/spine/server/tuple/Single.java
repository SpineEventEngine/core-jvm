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
import io.spine.server.tuple.Element.AValue;

import java.io.Serial;

import static io.spine.server.tuple.Element.value;

/**
 * A tuple containing only one element.
 *
 * <p>Used when returning an {@code Iterable} with a single element from a receptor
 * method, for better readability over {@code Iterable<E>} or {@code List<E>}.
 *
 * @param <A> the type of the element
 */
public class Single<A extends Message> extends Tuple implements AValue<A> {

    @Serial
    private static final long serialVersionUID = 0L;

    protected Single(A a) {
        super(a);
    }

    /**
     * Creates a new {@code Single} instance containing the specified value.
     */
    public static <A extends Message> Single<A> of(A a) {
        checkNotNullOrEmpty(Single.class, a);
        return new Single<>(a);
    }

    /**
     * Returns the contained value.
     */
    @Override
    public A getA() {
        return value(this, IndexOf.A);
    }

    /**
     * Always returns {@code true}.
     */
    @Override
    public boolean hasA() {
        return true;
    }
}
