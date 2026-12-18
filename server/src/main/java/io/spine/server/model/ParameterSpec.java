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

import com.google.errorprone.annotations.Immutable;
import io.spine.server.type.MessageEnvelope;

/**
 * A specification of {@linkplain Receptor receptor} parameters, specific for various
 * {@code HandlerMethod} implementations.
 *
 * <p>As long as handler methods are passed with a {@linkplain MessageEnvelope Message envelope},
 * the specification also transfers knowledge on how to extract the designed argument values
 * from the given envelope for the method with this parameter spec.
 *
 * <p>Implementing classes are required to be {@code enumeration}s.
 *
 * @param <E>
 *         the type of message envelope
 */
@Immutable
public interface ParameterSpec<E extends MessageEnvelope<?, ?, ?>> {

    /**
     * Tells if this specification of parameters matches the passed parameters.
     */
    boolean matches(MethodParams params);

    /**
     * Extracts the values to be used during the invocation of the method with
     * this parameter specification.
     *
     * @param envelope the envelope to use as a source
     * @return the values to use during the method invocation
     */
    ExtractedArguments extractArguments(E envelope);
}
