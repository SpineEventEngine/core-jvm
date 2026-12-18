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

package io.spine.client;

import io.spine.client.Filter.Operator;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Assertions;

import static io.spine.client.Filter.Operator.EQUAL;
import static io.spine.client.Filter.Operator.GREATER_OR_EQUAL;
import static io.spine.client.Filter.Operator.GREATER_THAN;
import static io.spine.client.Filter.Operator.LESS_OR_EQUAL;
import static io.spine.client.Filter.Operator.LESS_THAN;
import static io.spine.client.OperatorEvaluator.eval;

/**
 * Provides custom assertions for tests related
 * to {@link OperatorEvaluator#eval(Object, Operator, Object)}.
 */
final class OperatorAssertions {

    /** Prevents instantiation of this utility class. */
    private OperatorAssertions() {
    }

    static <T> void
    assertTrue(@Nullable T left, Operator operator, @Nullable T right, String message) {
        Assertions.assertTrue(eval(left, operator, right), message);
    }

    static <T>
    void assertTrue(@Nullable T left, Operator operator, @Nullable T right) {
        Assertions.assertTrue(eval(left, operator, right));
    }

    static <T> void
    assertFalse(@Nullable T left, Operator operator, @Nullable T right, String message) {
        Assertions.assertFalse(eval(left, operator, right), message);
    }

    static <T>
    void assertFalse(@Nullable T left, Operator operator, @Nullable T right) {
        Assertions.assertFalse(eval(left, operator, right));
    }

    static void assertGreater(Object left, Object right) {
        assertStrict(left, right, GREATER_THAN);
    }

    static void assertLess(Object left, Object right) {
        assertStrict(left, right, LESS_THAN);
    }

    static void assertGreaterOrEqual(Object obj, Object less) {
        assertNotStrict(obj, less, GREATER_OR_EQUAL, GREATER_THAN);
    }

    static void assertLessOrEqual(Object obj, Object less) {
        assertNotStrict(obj, less, LESS_OR_EQUAL, LESS_THAN);
    }

    private static void
    assertStrict(Object left, Object right, Operator operator) {
        assertTrue(left, operator, right);
        assertFalse(right, operator, left);
        assertFalse(left, EQUAL, right);
    }

    private static void
    assertNotStrict(Object obj, Object other, Operator operator, Operator strictOperator) {
        assertStrict(obj, other, strictOperator);

        assertTrue(obj, operator, obj);
        assertTrue(obj, EQUAL, obj);
    }
}
