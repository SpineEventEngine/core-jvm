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

package io.spine.server.delivery;

import com.google.common.collect.ImmutableList;

import java.util.ArrayList;
import java.util.List;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Exceptions observed during signal delivery.
 */
final class DeliveryErrors {

    private final ImmutableList<RuntimeException> errors;

    private DeliveryErrors(Builder builder) {
        this.errors = ImmutableList.copyOf(builder.errors);
    }

    /**
     * Creates a new instance of {@code Builder} for {@code DeliveryErrors} instances.
     *
     * @return new instance of {@code Builder}
     */
    public static Builder newBuilder() {
        return new Builder();
    }

    /**
     * Throws the observed exceptions.
     *
     * <p>If there are no exceptions, does nothing.
     *
     * <p>Strictly speaking, this method throws the first exception observed while delivering
     * a message batch. If there are many such exceptions, all the consequent ones are attached to
     * the first one as {@link Throwable#addSuppressed suppressed}.
     */
    void throwIfAny() {
        if (hasErrors()) {
            var first = errors.get(0);
            var other = this.errors.subList(1, this.errors.size());
            other.forEach(first::addSuppressed);
            throw first;
        }
    }

    /**
     * Tells if any exceptions were observed.
     */
    boolean hasErrors() {
        return !errors.isEmpty();
    }

    /**
     * A builder for the {@code DeliveryErrors} instances.
     */
    static final class Builder {

        private final List<RuntimeException> errors = new ArrayList<>();

        /**
         * Prevents direct instantiation.
         */
        private Builder() {
        }

        /**
         * Adds the exception observed while delivering a message.
         */
        void add(RuntimeException exception) {
            checkNotNull(exception);
            this.errors.add(exception);
        }

        /**
         * Creates a new instance of {@code DeliveryErrors}.
         *
         * @return new instance of {@code DeliveryErrors}
         */
        DeliveryErrors build() {
            return new DeliveryErrors(this);
        }
    }
}
