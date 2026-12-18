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
import io.spine.client.CompositeFilter.CompositeOperator;

import java.util.List;
import java.util.function.Predicate;

import static io.spine.util.Exceptions.newIllegalArgumentException;

/**
 * A message filter that is an {@linkplain #operator() operation} on other
 * message {@linkplain #filters() filters}.
 *
 * @param <M>
 *         the type of the filtered messages
 */
interface CompositeMessageFilter<M extends Message> extends MessageFilter<M> {

    /**
     * Obtains message filters included into this composite message filter.
     */
    List<MessageFilter<M>> filters();

    /**
     * Obtains the operator that will be used for combining enclosed message filters.
     *
     * @see CompositeOperator
     */
    CompositeOperator operator();

    /**
     * Verifies if this filter passed the message.
     */
    @Override
    @SuppressWarnings("EnumSwitchStatementWhichMissesCases") // OK for Proto enum.
    default boolean test(M message) {
        var filters = filters().stream();
        var operator = operator();
        Predicate<MessageFilter<M>> passesFilter = f -> f.test(message);
        return switch (operator) {
            case ALL -> filters.allMatch(passesFilter);
            case EITHER -> filters.anyMatch(passesFilter);
            default -> throw newIllegalArgumentException(
                    "Unknown composite filter operator `%s`.", operator);
        };
    }
}
