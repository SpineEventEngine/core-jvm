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

import com.google.errorprone.annotations.FormatMethod;
import com.google.errorprone.annotations.FormatString;
import io.spine.base.Mistake;

import java.io.Serial;

import static java.lang.String.format;

/**
 * A programming error in the definition of message processing.
 */
public class ModelError extends Mistake {

    @Serial
    private static final long serialVersionUID = 0L;

    protected ModelError(String message) {
        super(message);
    }

    @FormatMethod
    public ModelError(@FormatString String messageFormat, Object... args) {
        super(format(messageFormat, args));
    }

    public ModelError(Throwable cause) {
        super(cause);
    }
}
