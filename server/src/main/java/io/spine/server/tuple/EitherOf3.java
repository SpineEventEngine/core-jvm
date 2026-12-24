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
import io.spine.server.tuple.Element.BValue;
import io.spine.server.tuple.Element.CValue;

import java.io.Serial;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * A value that can be one of three possible types.
 *
 * @param <A> the type of the first alternative
 * @param <B> the type of the second alternative
 * @param <C> the type of the third alternative
 */
public final class EitherOf3<A extends Message, B extends Message, C extends Message>
    extends Either
    implements AValue<A>, BValue<B>, CValue<C> {

    @Serial
    private static final long serialVersionUID = 0L;

    private EitherOf3(Message value, IndexOf index) {
        super(value, index.value());
    }

    /**
     * Creates a new instance with {@code <A>} value.
     */
    public static <A extends Message, B extends Message, C extends Message>
    EitherOf3<A, B, C> withA(A a) {
        checkNotNull(a);
        var result = new EitherOf3<A, B, C>(a, IndexOf.A);
        return result;
    }

    /**
     * Creates a new instance with {@code <B>} value.
     */
    public static <A extends Message, B extends Message, C extends Message>
    EitherOf3<A, B, C> withB(B b) {
        checkNotNull(b);
        var result = new EitherOf3<A, B, C>(b, IndexOf.B);
        return result;
    }

    /**
     * Creates a new instance with {@code <C>} value.
     */
    public static <A extends Message, B extends Message, C extends Message>
    EitherOf3<A, B, C> withC(C c) {
        checkNotNull(c);
        var result = new EitherOf3<A, B, C>(c, IndexOf.C);
        return result;
    }

    /**
     * Obtains the value of the first alternative.
     *
     * @throws IllegalStateException if a value of another type is stored instead.
     * @return the stored value
     * @see #hasA()
     */
    @Override
    public A getA() {
        return get(this, IndexOf.A);
    }

    /**
     * Tells whether {@code <A>} value is stored.
     *
     * @return {@code true} if the first alternative value is set, {@code false} otherwise
     */
    @Override
    public boolean hasA() {
        return IndexOf.A.is(index());
    }

    /**
     * Obtains the value of the second alternative.
     *
     * @throws IllegalStateException if a value of another type is stored instead.
     * @return the stored value
     * @see #hasB()
     */
    @Override
    public B getB() {
        return get(this, IndexOf.B);
    }

    /**
     * Tells whether {@code <B>} value is stored.
     *
     * @return {@code true} if the second alternative value is set, {@code false} otherwise
     */
    @Override
    public boolean hasB() {
        return IndexOf.B.is(index());
    }

    /**
     * Obtains the value of the third alternative.
     *
     * @throws IllegalStateException if a value of another type is stored instead.
     * @return the stored value
     * @see #hasC()
     */
    @Override
    public C getC() {
        return get(this, IndexOf.C);
    }

    /**
     * Tells whether {@code <C>} value is stored.
     *
     * @return {@code true} if the third alternative value is set, {@code false} otherwise
     */
    @Override
    public boolean hasC() {
        return IndexOf.C.is(index());
    }
}
