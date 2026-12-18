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
import com.google.protobuf.Empty;
import com.google.protobuf.Message;
import com.google.protobuf.StringValue;
import com.google.protobuf.UInt32Value;
import io.spine.base.Time;
import io.spine.testing.TestValues;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static com.google.common.testing.SerializableTester.reserializeAndAssert;
import static com.google.common.truth.Truth.assertThat;
import static io.spine.testing.DisplayNames.NOT_ACCEPT_NULLS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("`Triplet` should")
@SuppressWarnings({"FieldNamingConvention", "InstanceVariableNamingConvention",
        /* Short vars are OK for tuple tests. */
        "ResultOfMethodCallIgnored" /* Methods are called to throw exception. */})
class TripletTest {

    private final StringValue a = TestValues.newUuidValue();
    private final BoolValue b = BoolValue.of(true);
    private final UInt32Value c = UInt32Value.newBuilder().setValue(128).build();

    private Triplet<StringValue, BoolValue, UInt32Value> triplet;

    @BeforeEach
    void setUp() {
        triplet = Triplet.of(a, b, c);
    }

    @Test
    @DisplayName(NOT_ACCEPT_NULLS)
    void passNullToleranceCheck() {
        new NullPointerTester().setDefault(Message.class, TestValues.newUuidValue())
                               .setDefault(Optional.class, Optional.of(Time.currentTime()))
                               .testAllPublicStaticMethods(Triplet.class);
    }

    @Test
    @DisplayName("support equality")
    void supportEquality() {
        new EqualsTester().addEqualityGroup(Triplet.of(a, b, c), Triplet.of(a, b, c))

                          .addEqualityGroup(Triplet.withNullable(a, b, c))
                          .addEqualityGroup(Triplet.withNullable(a, b, null))

                          .addEqualityGroup(Triplet.withNullable2(a, b, c))
                          .addEqualityGroup(Triplet.withNullable2(a, b, null))
                          .addEqualityGroup(Triplet.withNullable2(a, null, c))
                          .addEqualityGroup(Triplet.withNullable2(a, null, null))
                          .testEquals();
    }

    @Nested
    @DisplayName("prohibit default value for")
    class ProhibitDefault {

        @Test
        @DisplayName("A")
        void a() {
            assertThrows(IllegalArgumentException.class,
                         () -> Triplet.of(StringValue.getDefaultInstance(), b, c));
        }

        @Test
        @DisplayName("B")
        void b() {
            assertThrows(IllegalArgumentException.class,
                         () -> Triplet.of(a, StringValue.getDefaultInstance(), c));
        }

        @Test
        @DisplayName("C")
        void c() {
            assertThrows(IllegalArgumentException.class,
                         () -> Triplet.of(a, b, StringValue.getDefaultInstance()));
        }
    }

    @Test
    @DisplayName("return values")
    void returnValues() {
        assertEquals(a, triplet.getA());
        assertEquals(b, triplet.getB());
        assertEquals(c, triplet.getC());
    }

    @Test
    @DisplayName("tell if elements are present if they are indeed set")
    void tellElementsPresent() {
        assertThat(triplet.hasA()).isTrue();
        assertThat(triplet.hasB()).isTrue();
        assertThat(triplet.hasC()).isTrue();
    }

    @Test
    @DisplayName("tell if elements are absent if set as `null`")
    void tellElementsAbsent() {
        assertThat(Triplet.withNullable(a, b, null)
                          .hasC()).isFalse();
        assertThat(Triplet.withNullable2(a, null, null)
                          .hasB()).isFalse();
    }

    @Nested
    @DisplayName("allow optional elements")
    class AllowOptionalElements {

        @Test
        @DisplayName("present")
        void present() {
            var optTriplet = Triplet.withNullable2(a, b, c);

            assertEquals(a, optTriplet.getA());
            assertEquals(Optional.of(b), optTriplet.getB());
            assertEquals(Optional.of(c), optTriplet.getC());
        }

        @Test
        @DisplayName("empty")
        void empty() {
            Triplet<StringValue, Optional<BoolValue>, Optional<UInt32Value>> optTriplet =
                    Triplet.withNullable2(a, null, null);

            assertEquals(a, optTriplet.getA());
            assertEquals(Optional.empty(), optTriplet.getB());
            assertEquals(Optional.empty(), optTriplet.getC());
        }
    }

    @Nested
    @DisplayName("in iterator, return")
    class ReturnInIterator {

        @Test
        @DisplayName("ordinary values")
        void ordinary() {
            var iterator = triplet.iterator();

            assertEquals(a, iterator.next());
            assertEquals(b, iterator.next());
            assertEquals(c, iterator.next());
            assertFalse(iterator.hasNext());
        }

        @Test
        @DisplayName("Empty values")
        void empty() {
            Triplet<StringValue, Optional<BoolValue>, Optional<UInt32Value>> optTriplet =
                    Triplet.withNullable2(a, null, null);

            var iterator = optTriplet.iterator();

            assertEquals(a, iterator.next());
            assertEquals(Empty.getDefaultInstance(), iterator.next());
            assertEquals(Empty.getDefaultInstance(), iterator.next());
            assertFalse(iterator.hasNext());
        }

        @Test
        @DisplayName("Optional values")
        void optional() {
            var optTriplet = Triplet.withNullable2(a, b, c);

            var iterator = optTriplet.iterator();

            assertEquals(a, iterator.next());
            assertEquals(b, iterator.next());
            assertEquals(c, iterator.next());
            assertFalse(iterator.hasNext());
        }
    }

    @Test
    @DisplayName("be serializable")
    void serialize() {
        reserializeAndAssert(Triplet.of(a, b, c));

        reserializeAndAssert(Triplet.withNullable(a, b, c));
        reserializeAndAssert(Triplet.withNullable(a, b, null));

        reserializeAndAssert(Triplet.withNullable2(a, null, null));
        reserializeAndAssert(Triplet.withNullable2(a, b, null));
        reserializeAndAssert(Triplet.withNullable2(a, null, c));
    }
}
