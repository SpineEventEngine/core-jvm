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
import com.google.protobuf.Message;
import io.spine.test.tuple.quartet.Bear;
import io.spine.test.tuple.quartet.Donkey;
import io.spine.test.tuple.quartet.Goat;
import io.spine.test.tuple.quartet.Instrument;
import io.spine.test.tuple.quartet.Monkey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static com.google.common.testing.SerializableTester.reserializeAndAssert;
import static com.google.common.truth.Truth.assertThat;
import static io.spine.testing.DisplayNames.NOT_ACCEPT_NULLS;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SuppressWarnings("DuplicateStringLiteralInspection") // Common test display names.
@DisplayName("Quartet should")
class QuartetTest {

    private final Monkey monkey = Monkey.newBuilder()
                                        .setMessage("Show must go on!")
                                        .setInstrument(Instrument.VIOLIN)
                                        .build();

    private final Donkey donkey = Donkey.newBuilder()
                                        .setMessage("Let's play!")
                                        .setInstrument(Instrument.ALTO_VIOLIN)
                                        .build();

    private final Goat goat = Goat.newBuilder()
                                  .setMessage("We will rock you!")
                                  .setInstrument(Instrument.VIOLIN)
                                  .build();

    private final Bear bear = Bear.newBuilder()
                                  .setMessage("Why not?")
                                  .setInstrument(Instrument.BASS)
                                  .build();

    private Quartet<Monkey, Donkey, Goat, Bear> quartet;

    @BeforeEach
    void setUp() {
        quartet = Quartet.of(monkey, donkey, goat, bear);
    }

    @Test
    @DisplayName(NOT_ACCEPT_NULLS)
    void passNullToleranceCheck() {
        new NullPointerTester().setDefault(Message.class, goat)
                               .setDefault(Optional.class, Optional.of(goat))
                               .testAllPublicStaticMethods(Quartet.class);
    }

    @Test
    @DisplayName("be serializable")
    void serialize() {
        reserializeAndAssert(Quartet.of(monkey, donkey, goat, bear));

        reserializeAndAssert(Quartet.withNullable(monkey, donkey, goat, bear));
        reserializeAndAssert(Quartet.withNullable(monkey, donkey, goat, null));

        reserializeAndAssert(Quartet.withNullable2(monkey, donkey, goat, bear));
        reserializeAndAssert(Quartet.withNullable2(monkey, donkey, null, bear));
        reserializeAndAssert(Quartet.withNullable2(monkey, donkey, goat, null));
        reserializeAndAssert(Quartet.withNullable2(monkey, donkey, null, null));

        reserializeAndAssert(Quartet.withNullable3(monkey, donkey, goat, bear));
        reserializeAndAssert(Quartet.withNullable3(monkey, null, goat, bear));
        reserializeAndAssert(Quartet.withNullable3(monkey, donkey, null, bear));
        reserializeAndAssert(Quartet.withNullable3(monkey, donkey, goat, null));
        reserializeAndAssert(Quartet.withNullable3(monkey, null, null, null));
    }

    @Test
    @DisplayName("support equality")
    void supportEquality() {
        new EqualsTester()
                .addEqualityGroup(Quartet.of(monkey, donkey, goat, bear),
                                  Quartet.of(monkey, donkey, goat, bear))

                .addEqualityGroup(Quartet.of(bear, donkey, monkey, goat))

                .addEqualityGroup(Quartet.withNullable(monkey, donkey, goat, bear))
                .addEqualityGroup(Quartet.withNullable(monkey, donkey, goat, null))

                .addEqualityGroup(Quartet.withNullable2(monkey, donkey, goat, bear))
                .addEqualityGroup(Quartet.withNullable2(monkey, donkey, null, null))

                .addEqualityGroup(Quartet.withNullable3(monkey, donkey, goat, bear))
                .addEqualityGroup(Quartet.withNullable3(monkey, null, null, null))
                .testEquals();
    }

    @Test
    @DisplayName("return elements")
    void returnElements() {
        assertEquals(monkey, quartet.getA());
        assertEquals(donkey, quartet.getB());
        assertEquals(goat, quartet.getC());
        assertEquals(bear, quartet.getD());
    }

    @Test
    @DisplayName("tell if elements are present if they are indeed set")
    void tellElementsPresent() {
        assertThat(quartet.hasA()).isTrue();
        assertThat(quartet.hasB()).isTrue();
        assertThat(quartet.hasC()).isTrue();
        assertThat(quartet.hasD()).isTrue();
    }

    @Test
    @DisplayName("tell if elements are absent if set as `null`")
    void tellElementsAbsent() {
        assertThat(Quartet.withNullable(monkey, donkey, goat, null)
                          .hasD()).isFalse();
        assertThat(Quartet.withNullable2(monkey, donkey, null, null)
                          .hasC()).isFalse();
        assertThat(Quartet.withNullable3(monkey, null, null, null)
                          .hasB()).isFalse();
    }
}
