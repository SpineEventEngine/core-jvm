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
import io.spine.base.Field;
import io.spine.protobuf.TypeConverter;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.client.OperatorEvaluator.eval;
import static io.spine.type.Classes.sourceName;
import static io.spine.util.Exceptions.newIllegalArgumentException;

/**
 * Augments {@link Filter} with useful methods.
 */
@GeneratedMixin
interface FilterMixin extends FilterOrBuilder, MessageFilter<Message> {

    /**
     * Verifies that the filter can be applied to the given {@code target}.
     *
     * <p>Makes sure the field specified in the filter is a valid entity column or a message field
     * in the type enclosed by the {@code target}.
     *
     * @throws IllegalStateException
     *         if the field is not present in the target type or doesn't satisfy the constraints
     */
    default void checkCanApplyTo(Target target) {
        checkNotNull(target);
        var field = new FilteringField(this);
        field.checkAppliesTo(target);
    }

    /**
     * Verifies if this filter passed the message.
     */
    @Override
    default boolean test(Message message) {
        var field = Field.withPath(getFieldPath());
        var actual = field.valueIn(message);
        var requiredAsAny = getValue();
        var required = TypeConverter.toObject(requiredAsAny, actual.getClass());
        try {
            return eval(actual, getOperator(), required);
        } catch (IllegalArgumentException e) {
            throw newIllegalArgumentException(
                    e,
                    "Filter value `%s` cannot be properly compared to" +
                            " the message field `%s` of the class `%s`.",
                    required, field, sourceName(actual.getClass())
            );
        }
    }
}
