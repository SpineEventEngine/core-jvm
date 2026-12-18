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

import com.google.protobuf.Message;
import io.spine.value.ValueHolder;
import java.io.Serial;

/**
 * A typed wrapper around the {@link Filter} instance.
 *
 * @param <M>
 *         the type of a filtered message
 */
@SuppressWarnings("AbstractClassWithoutAbstractMethods")
// Prevent instantiation of this abstract filter in favor of concrete descendants.
abstract class TypedFilter<M extends Message>
        extends ValueHolder<Filter>
        implements MessageFilter<M> {

    @Serial
    private static final long serialVersionUID = 0L;

    TypedFilter(Filter value) {
        super(value);
    }

    Filter filter() {
        return value();
    }

    @Override
    public boolean test(M m) {
        return filter().test(m);
    }
}
