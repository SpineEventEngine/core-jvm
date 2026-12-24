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

import com.google.protobuf.BoolValue;
import com.google.protobuf.Empty;
import com.google.protobuf.Message;
import com.google.protobuf.StringValue;
import com.google.protobuf.Timestamp;
import io.spine.base.Time;
import io.spine.server.tuple.Element.AValue;
import io.spine.server.tuple.Element.BValue;
import io.spine.testing.TestValues;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("`Tuple` should")
@SuppressWarnings({
        "FieldNamingConvention",
        "InstanceVariableNamingConvention" /* OK for tuple entry values. */
})
class TupleTest {

    private final StringValue a = TestValues.newUuidValue();
    private final EitherOf2<Timestamp, BoolValue> b = EitherOf2.withA(Time.currentTime());

    private TTuple<StringValue, EitherOf2<Timestamp, BoolValue>> tuple;

    @BeforeEach
    void setUp() {
        tuple = new TTuple<>(a, b);
    }

    @Test
    @DisplayName("prohibit `Empty` values")
    void prohibitEmptyValues() {
        assertThrows(IllegalArgumentException.class,
                     () -> new TTuple<>(TestValues.newUuidValue(), Empty.getDefaultInstance()));
    }

    @Test
    @DisplayName("allow `Either` argument")
    void allowEitherArgument() {
        assertEquals(a, tuple.getA());
        assertEquals(b, tuple.getB());
    }

    @Test
    @DisplayName("return value from `Either` on iteration")
    void returnValueOnIteration() {
        var iterator = tuple.iterator();

        assertEquals(a, iterator.next());
        assertEquals(b.getA(), iterator.next());
        assertFalse(iterator.hasNext());
    }

    /**
     * Descendant to test abstract base.
     */
    @SuppressWarnings("unchecked")
    private static class TTuple<A extends Message, B>
            extends Tuple
            implements AValue<A>, BValue<B> {

        private static final long serialVersionUID = 0L;

        TTuple(A a, B b) {
            super(a, b);
        }

        @Override
        public A getA() {
            return (A) get(0);
        }

        @Override
        public boolean hasA() {
            return isOptionalPresent(getA());
        }

        @Override
        public B getB() {
            return (B) get(1);
        }

        @Override
        public boolean hasB() {
            return isOptionalPresent(getB());
        }
    }
}
