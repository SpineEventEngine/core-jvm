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

import com.google.common.base.Objects;
import com.google.common.collect.ImmutableList;
import com.google.errorprone.annotations.Immutable;
import io.spine.server.type.MessageEnvelope;

import java.lang.reflect.Method;
import java.util.Optional;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Specifies allowed combinations of parameters that a handler method may accept.
 *
 * @param <E>
 *          the type of the message envelope passed to the handler methods
 */
@Immutable
public final class AllowedParams<E extends MessageEnvelope<?, ?, ?>> {

    private final ImmutableList<? extends ParameterSpec<E>> specs;

    /**
     * Constructs a new instance using passed parameter specifications.
     *
     * @param spec
     *         specification of allowed parameters in the order of importance
     */
    @SafeVarargs
    public AllowedParams(ParameterSpec<E>... spec) {
        checkNotNull(spec);
        this.specs = ImmutableList.copyOf(spec);
    }

    /**
     * Finds matching parameter specification based on the parameters of the given method and
     * the class, describing the parameter specification.
     *
     * @param method
     *         the method, whose parameter list is used to match the parameter specification
     * @return the matching parameter spec,
     *         or {@link Optional#empty() Optional.empty()} if no matching specification is found
     */
    Optional<? extends ParameterSpec<E>> findMatching(Method method) {
        var params = MethodParams.of(method);
        var result = specs.stream()
                     .filter(spec -> spec.matches(params))
                     .findFirst();
        return result;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        var params = (AllowedParams<?>) o;
        return Objects.equal(specs, params.specs);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(specs);
    }
}
