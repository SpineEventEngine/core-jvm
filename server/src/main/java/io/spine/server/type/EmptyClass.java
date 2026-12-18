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

package io.spine.server.type;

import com.google.protobuf.Empty;
import io.spine.type.MessageClass;

/**
 * The class of an {@link Empty} message.
 */
public final class EmptyClass extends MessageClass<Empty> {

    private static final long serialVersionUID = 0L;
    private static final EmptyClass INSTANCE = new EmptyClass();

    private EmptyClass() {
        super(Empty.class);
    }

    /**
     * Returns the single instance of the {@code EmptyClass}.
     */
    public static EmptyClass instance() {
        return INSTANCE;
    }

    private Object readResolve() {
        return INSTANCE;
    }
}
