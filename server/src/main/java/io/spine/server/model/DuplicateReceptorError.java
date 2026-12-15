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

import java.io.Serial;
import java.lang.annotation.Annotation;
import java.util.Collection;

/**
 * Indicates that more than one handling method for the same message class is present
 * in the declaring class.
 */
public final class DuplicateReceptorError extends ModelError {

    /**
     * The ID of the suppression which turns off the compile-time check
     * of duplicate receptors for a method or a class.
     *
     * <p>It is {@code @Suppress("DuplicateReceptor")} in Kotlin and
     * {@code @SuppressWarnings("DuplicateReceptor")} in Java. The runtime ignores it,
     * so a class with duplicate receptors is rejected anyway. The suppression allows
     * compiling such classes for tests.
     */
    public static final String SUPPRESSION_ID = "DuplicateReceptor";

    @Serial
    private static final long serialVersionUID = 0L;

    /**
     * Creates the error about receptors which receive the same messages.
     *
     * @param declaringClass
     *         the class which declares the receptors
     * @param receptors
     *         all the receptors of the class with the same dispatch key, at least two
     * @param annotation
     *         the annotation of the receptors
     */
    DuplicateReceptorError(Class<?> declaringClass,
                           Collection<? extends Receptor<?, ?, ?>> receptors,
                           Class<? extends Annotation> annotation) {
        super(ReceptorDiagnostics.duplicateReceptors(declaringClass, receptors, annotation));
    }
}
