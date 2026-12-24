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

import io.spine.type.Classes;

import java.io.Serial;
import java.lang.reflect.Method;

/**
 * An error indicating that two message handlers have clashing
 * {@linkplain io.spine.core.Where @Where filtering} signatures.
 *
 * <p>Two handlers clash if they handle the same type of message but filter messages by different
 * fields. For example:
 * <pre>
 *     {@code
 *     \@Subscribe
 *     public void onProject(@Where(field = "member_count", equals = "0") ProjectStarted event) {
 *     }
 *
 *     \@Subscribe
 *     public void onStarted(@Where(field = "by.admin", equals = "false") ProjectStarted event) {
 *     }
 *     }
 * </pre>
 *
 * <p>Both methods {@code onProject} and {@code onStarted} subscribe to {@code ProjectStarted} but
 * filter the events by {@code member_count} and {@code by.admin} fields respectively. This is
 * an invalid situation, since both filters could be satisfied simultaneously.
 */
public final class HandlerFieldFilterClashError extends ModelError {

    /**
     * The ID of the suppression which turns off the compile-time check
     * of clashing filters for a method or a class.
     *
     * <p>It is {@code @Suppress("ReceptorFilterClash")} in Kotlin and
     * {@code @SuppressWarnings("ReceptorFilterClash")} in Java. The runtime ignores it,
     * so a class with clashing filters is rejected anyway. The suppression allows
     * compiling such classes for tests.
     */
    public static final String SUPPRESSION_ID = "ReceptorFilterClash";

    @Serial
    private static final long serialVersionUID = 0L;

    HandlerFieldFilterClashError(Class<?> containingClass,
                                 Method firstMethod,
                                 Method secondMethod) {
        super(SignatureTexts.filterClash(
                Classes.sourceName(containingClass),
                Methods.reference(firstMethod),
                Methods.reference(secondMethod)
        ));
    }
}
