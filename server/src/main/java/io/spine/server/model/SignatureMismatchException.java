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

import java.lang.reflect.Method;

/**
 * Thrown for a {@linkplain Receptor receptor} in case
 * its {@link Receptor#rawMethod() wrapped method} does not match
 * {@linkplain ReceptorSignature method signature}, set for the handler.
 *
 * <p>The compile-time check can be suppressed with {@link ReceptorRules#SUPPRESSION_ID}.
 */
public class SignatureMismatchException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    SignatureMismatchException(Method method, Iterable<SignatureMismatch> mismatches) {
        super(SignatureMismatch.formatMsg(method, mismatches));
    }
}
