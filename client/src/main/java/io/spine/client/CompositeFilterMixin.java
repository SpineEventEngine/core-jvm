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
import io.spine.annotation.GeneratedMixin;
import io.spine.client.CompositeFilter.CompositeOperator;

import java.util.List;

/**
 * Augments {@link CompositeFilter} with useful methods.
 */
@GeneratedMixin
interface CompositeFilterMixin extends CompositeFilterOrBuilder, CompositeMessageFilter<Message> {

    @Override
    default List<MessageFilter<Message>> filters() {
        var filterList = getFilterList();
        @SuppressWarnings("unchecked") /* The cast below is safe (see
         https://dev.java/learn/language/fp/generics/intro/#generics-inheritance-subtypes
         for details). `Filter` does implement `MessageFilter<Message>` via `FilterMixin`. */
        var list = (List<MessageFilter<Message>>) (List<?>) filterList;
        return list;
    }

    @Override
    default CompositeOperator operator() {
        return getOperator();
    }
}
