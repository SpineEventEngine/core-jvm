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

import com.google.common.base.MoreObjects;
import com.google.errorprone.annotations.Immutable;

import java.util.Objects;
import java.util.concurrent.TimeUnit;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * A timout value with a unit.
 *
 * @implNote This class is created instead of reusing {@code okio.Timeout} to avoid
 *         dependency on the library, which is a transitive dependency of gRPC.
 *         Also, {@code okio.Timeout} does a lot more than we need in this package.
 */
@Immutable
public final class Timeout {

    private final long value;
    private final TimeUnit unit;

    static Timeout of(long value, TimeUnit unit) {
        checkNotNull(unit);
        return new Timeout(value, unit);
    }

    private Timeout(long value, TimeUnit unit) {
        this.value = value;
        this.unit = unit;
    }

    long value() {
        return value;
    }

    TimeUnit unit() {
        return unit;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        var timeout = (Timeout) o;
        return value == timeout.value &&
                unit == timeout.unit;
    }

    @Override
    public int hashCode() {
        return Objects.hash(value, unit);
    }

    @Override
    @SuppressWarnings("DuplicateStringLiteralInspection") // local field name semantics
    public String toString() {
        return MoreObjects.toStringHelper(this)
                          .add("value", value)
                          .add("unit", unit)
                          .toString();
    }
}
