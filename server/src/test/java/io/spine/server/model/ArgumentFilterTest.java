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

package io.spine.server.model;

import com.google.common.testing.NullPointerTester;
import io.spine.base.EventMessage;
import io.spine.base.FieldPath;
import io.spine.server.model.given.filter.BeanAdded;
import io.spine.type.TypeName;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.server.model.ArgumentFilter.createFilter;
import static io.spine.server.model.given.filter.Bucket.everythingElse;
import static io.spine.server.model.given.filter.Bucket.onlyPeas;
import static io.spine.server.model.given.filter.Legume.BEAN;
import static io.spine.server.model.given.filter.Legume.PEA;

@DisplayName("`ArgumentFilter` should")
class ArgumentFilterTest {

    @Test
    @DisplayName("pass `null`-tolerance check")
    void nullTolerance() {
        new NullPointerTester()
                .setDefault(FieldPath.class, FieldPath.getDefaultInstance())
                .setDefault(TypeName.class, TypeName.of(FieldPath.class))
                .testAllPublicStaticMethods(ArgumentFilter.class);
    }

    @Test
    @DisplayName("create instance for `@Where` annotation")
    void onWhere() {
        var filter = createFilter(onlyPeas());
        assertThat(filter.acceptsAll())
                .isFalse();
        assertThat(filter.pathLength())
                .isEqualTo(1);
        assertThat(filter.expectedValue())
                .isEqualTo(PEA);
        assertThat(filter.test(peasAdded()))
                .isTrue();
        assertThat(filter.test(beansAdded()))
                .isFalse();
    }

    @Test
    @DisplayName("create empty filter if not annotated")
    void emptyFilter() {
        var filter = createFilter(everythingElse());
        assertThat(filter.acceptsAll())
                .isTrue();
        assertThat(filter.pathLength())
                .isEqualTo(0);
    }

    private static EventMessage peasAdded() {
        return BeanAdded.newBuilder()
                .setNumber(1)
                .setKind(PEA)
                .build();
    }

    private static EventMessage beansAdded() {
        return BeanAdded.newBuilder()
                .setNumber(1)
                .setKind(BEAN)
                .build();
    }
}
