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

import com.google.common.collect.ImmutableList;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.Method;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * The checker of the exception types thrown by a {@link Method}.
 *
 * <p>This class checks whether exception types thrown by the method match the provided list of
 * allowed exception types.
 *
 * <p>If such check fails, the {@link IllegalStateException} will be thrown. If the check passes,
 * no action is performed.
 */
final class MethodExceptionCheck {

    private final Method method;
    private final @Nullable Class<? extends Throwable> allowedThrowable;

    /**
     * Creates new instance of the check for the passed method and allowed {@code Throwable}.
     */
    static MethodExceptionCheck check(Method method,
                                      @Nullable Class<? extends Throwable> allowedThrowable) {
        checkNotNull(method);
        return new MethodExceptionCheck(method, allowedThrowable);
    }

    private MethodExceptionCheck(Method method, @Nullable Class<? extends Throwable> throwable) {
        this.method = method;
        this.allowedThrowable = throwable;
    }

    /**
     * Obtains prohibited exception types thrown by the method.
     *
     * @return the list containing prohibited exceptions, or
     *         an empty list if the method does not declare such exceptions
     */
    ImmutableList<Class<? extends Throwable>> findProhibited() {
        var thrownExceptions = method.getExceptionTypes();
        if (thrownExceptions.length == 0) {
            return ImmutableList.of();
        }
        ImmutableList.Builder<Class<? extends Throwable>> result = ImmutableList.builder();
        for (var exceptionType : thrownExceptions) {
            if (allowedThrowable == null || !allowedThrowable.isAssignableFrom(exceptionType)) {
                @SuppressWarnings("unchecked")  // As all exceptions extend `Throwable`.
                var asThrowableCls =
                        (Class<? extends Throwable>) exceptionType;
                result.add(asThrowableCls);
            }
        }
        return result.build();
    }
}
