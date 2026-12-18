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

import com.google.common.testing.EqualsTester;
import com.google.common.testing.NullPointerTester;
import com.google.protobuf.BoolValue;
import com.google.protobuf.StringValue;
import com.google.protobuf.Timestamp;
import com.google.protobuf.UInt32Value;
import io.spine.base.Time;
import io.spine.testing.TestValues;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static com.google.common.testing.SerializableTester.reserializeAndAssert;
import static io.spine.testing.DisplayNames.NOT_ACCEPT_NULLS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("`EitherOfFour` should")
@SuppressWarnings({"FieldNamingConvention", "InstanceVariableNamingConvention",
        /* Short vars are OK for tuple tests. */
        "DuplicateStringLiteralInspection" /* Common test display names. */,
        "ResultOfMethodCallIgnored" /* Methods are called to throw exception. */})
class EitherOf4Test {

    private final StringValue a = TestValues.newUuidValue();
    private final BoolValue b = BoolValue.of(true);
    private final Timestamp c = Time.currentTime();
    private final UInt32Value d = UInt32Value.newBuilder().setValue(1024).build();

    private EitherOf4<StringValue, BoolValue, Timestamp, UInt32Value> eitherWithA;
    private EitherOf4<StringValue, BoolValue, Timestamp, UInt32Value> eitherWithB;
    private EitherOf4<StringValue, BoolValue, Timestamp, UInt32Value> eitherWithC;
    private EitherOf4<StringValue, BoolValue, Timestamp, UInt32Value> eitherWithD;

    @BeforeEach
    void setUp() {
        eitherWithA = EitherOf4.withA(a);
        eitherWithB = EitherOf4.withB(b);
        eitherWithC = EitherOf4.withC(c);
        eitherWithD = EitherOf4.withD(d);
    }

    @Test
    @DisplayName(NOT_ACCEPT_NULLS)
    void passNullToleranceCheck() {
        new NullPointerTester().testAllPublicStaticMethods(EitherOf4.class);
    }

    @Test
    @DisplayName("support equality")
    void supportEquality() {
        new EqualsTester().addEqualityGroup(eitherWithA, EitherOf4.withA(a))
                          .addEqualityGroup(eitherWithB)
                          .addEqualityGroup(eitherWithC)
                          .addEqualityGroup(eitherWithD)
                          .testEquals();
    }

    @Test
    @DisplayName("return values")
    void returnValues() {
        assertEquals(a, eitherWithA.getA());
        assertEquals(b, eitherWithB.getB());
        assertEquals(c, eitherWithC.getC());
        assertEquals(d, eitherWithD.getD());
    }

    @Test
    @DisplayName("tell if the values are set")
    void reportHasValues() {
        assertTrue(eitherWithA.hasA());
        assertFalse(eitherWithA.hasB());
        assertFalse(eitherWithA.hasC());
        assertFalse(eitherWithA.hasD());

        assertTrue(eitherWithB.hasB());
        assertFalse(eitherWithB.hasA());
        assertFalse(eitherWithB.hasC());
        assertFalse(eitherWithB.hasD());

        assertTrue(eitherWithC.hasC());
        assertFalse(eitherWithC.hasA());
        assertFalse(eitherWithC.hasB());
        assertFalse(eitherWithC.hasD());

        assertTrue(eitherWithD.hasD());
        assertFalse(eitherWithD.hasA());
        assertFalse(eitherWithD.hasB());
        assertFalse(eitherWithD.hasC());
    }

    @Test
    @DisplayName("return value index")
    void returnValueIndex() {
        assertEquals(0, eitherWithA.index());
        assertEquals(1, eitherWithB.index());
        assertEquals(2, eitherWithC.index());
        assertEquals(3, eitherWithD.index());
    }

    @Test
    @DisplayName("return only one value in iteration")
    void provideProperIterator() {
        var iteratorA = eitherWithA.iterator();

        assertEquals(a, iteratorA.next());
        assertFalse(iteratorA.hasNext());

        var iteratorB = eitherWithB.iterator();

        assertEquals(b, iteratorB.next());
        assertFalse(iteratorB.hasNext());

        var iteratorC = eitherWithC.iterator();

        assertEquals(c, iteratorC.next());
        assertFalse(iteratorC.hasNext());

        var iteratorD = eitherWithD.iterator();

        assertEquals(d, iteratorD.next());
        assertFalse(iteratorD.hasNext());
    }

    @Test
    @DisplayName("be serializable")
    void serialize() {
        reserializeAndAssert(eitherWithA);
        reserializeAndAssert(eitherWithB);
        reserializeAndAssert(eitherWithC);
        reserializeAndAssert(eitherWithD);
    }

    @Nested
    @DisplayName("when A is set, prohibit obtaining")
    class ProhibitObtainingForA {

        @Test
        @DisplayName("B")
        void b() {
            assertThrows(IllegalStateException.class, () -> eitherWithA.getB());
        }

        @Test
        @DisplayName("C")
        void c() {
            assertThrows(IllegalStateException.class, () -> eitherWithA.getC());
        }

        @Test
        @DisplayName("D")
        void d() {
            assertThrows(IllegalStateException.class, () -> eitherWithA.getD());
        }
    }

    @Nested
    @DisplayName("when B is set, prohibit obtaining")
    class ProhibitObtainingForB {

        @Test
        @DisplayName("A")
        void a() {
            assertThrows(IllegalStateException.class, () -> eitherWithB.getA());
        }

        @Test
        @DisplayName("C")
        void c() {
            assertThrows(IllegalStateException.class, () -> eitherWithB.getC());
        }

        @Test
        @DisplayName("D")
        void d() {
            assertThrows(IllegalStateException.class, () -> eitherWithB.getD());
        }
    }

    @Nested
    @DisplayName("when C is set, prohibit obtaining")
    class ProhibitObtainingForC {

        @Test
        @DisplayName("A")
        void a() {
            assertThrows(IllegalStateException.class, () -> eitherWithC.getA());
        }

        @Test
        @DisplayName("B")
        void b() {
            assertThrows(IllegalStateException.class, () -> eitherWithC.getB());
        }

        @Test
        @DisplayName("D")
        void d() {
            assertThrows(IllegalStateException.class, () -> eitherWithC.getD());
        }
    }

    @Nested
    @DisplayName("when D is set, prohibit obtaining")
    class ProhibitObtainingForD {

        @Test
        @DisplayName("A")
        void a() {
            assertThrows(IllegalStateException.class, () -> eitherWithD.getA());
        }

        @Test
        @DisplayName("B")
        void b() {
            assertThrows(IllegalStateException.class, () -> eitherWithD.getB());
        }

        @Test
        @DisplayName("C")
        void c() {
            assertThrows(IllegalStateException.class, () -> eitherWithD.getC());
        }
    }
}
