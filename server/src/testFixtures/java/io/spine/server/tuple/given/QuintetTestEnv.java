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

package io.spine.server.tuple.given;

import io.spine.server.tuple.Quintet;
import io.spine.test.tuple.quintet.InstrumentNumber;
import io.spine.test.tuple.quintet.Viola;
import io.spine.test.tuple.quintet.Violin;
import io.spine.test.tuple.quintet.ViolinCello;

import static io.spine.server.tuple.given.QuintetTestEnv.InstrumentFactory.newViola;
import static io.spine.server.tuple.given.QuintetTestEnv.InstrumentFactory.newViolin;
import static io.spine.server.tuple.given.QuintetTestEnv.InstrumentFactory.newViolinCello;
import static io.spine.validation.Validate.check;

public class QuintetTestEnv {

    /** Prevents instantiation of this utility class. */
    private QuintetTestEnv() {
    }

    /**
     * Creates typical <a href="https://en.wikipedia.org/wiki/String_quintet">String quintets</a>.
     */
    public static class QuintetFactory {

        public static final InstrumentNumber NUM_1 = InstrumentNumber
                .newBuilder()
                .setValue(1)
                .build();

        public static final InstrumentNumber NUM_2 = InstrumentNumber
                .newBuilder()
                .setValue(2)
                .build();

        /** Prevents instantiation of this utility class. */
        private QuintetFactory() {
        }

        public static Quintet<Violin, Violin, Viola, ViolinCello, ViolinCello> newCelloQuintet() {
            return Quintet.of(newViolin(NUM_1),
                              newViolin(NUM_2),
                              newViola(),
                              newViolinCello(NUM_1),
                              newViolinCello(NUM_2));
        }

        public static Quintet<Violin, Violin, Viola, Viola, ViolinCello> newViolaQuintet() {
            return Quintet.of(newViolin(NUM_1),
                              newViolin(NUM_2),
                              newViola(NUM_1),
                              newViola(NUM_2),
                              newViolinCello());
        }
    }

    /**
     * Creates instruments.
     */
    public static class InstrumentFactory {

        /** Prevents instantiation of this utility class. */
        private InstrumentFactory() {
        }

        public static Violin newViolin(InstrumentNumber number) {
            var result = Violin.newBuilder()
                    .setNumber(number)
                    .build();
            check(result);
            return result;
        }

        public static Viola newViola() {
            var result = Viola.newBuilder()
                    .setSingle(true)
                    .build();
            check(result);
            return result;
        }

        public static Viola newViola(InstrumentNumber number) {
            var result = Viola.newBuilder()
                    .setNumber(number)
                    .build();
            check(result);
            return result;
        }

        public static ViolinCello newViolinCello(InstrumentNumber number) {
            var result = ViolinCello.newBuilder()
                    .setNumber(number)
                    .build();
            check(result);
            return result;
        }

        public static ViolinCello newViolinCello() {
            var result = ViolinCello.newBuilder()
                    .setSingle(true)
                    .build();
            check(result);
            return result;
        }
    }
}
