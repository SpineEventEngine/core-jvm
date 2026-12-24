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

/**
 * Defines the indexes of the elements in tuples.
 *
 * <p>Serves to replace numerous "magic numbers" across the codebase.
 *
 * <p>Each index is put into a correspondence to the capital letter that is used as to name
 * a generic parameter in the tuple's declaration.
 */
enum IndexOf {

    /**
     * The index of the first element in tuples.
     */
    A(0),

    /**
     * The index of the second element in tuples.
     */
    B(1),

    /**
     * The index of the third element in tuples.
     */
    C(2),

    /**
     * The index of the fourth element in tuples.
     */
    D(3),

    /**
     * The index of the fifth element in tuples.
     */
    E(4);

    private final int value;

    IndexOf(int value) {
        this.value = value;
    }

    /**
     * Returns the index value.
     */
    int value() {
        return value;
    }

    /**
     * Tells whether the passed value equals to the index value of this instance.
     */
    boolean is(int value) {
        return value == this.value;
    }
}
