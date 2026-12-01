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

package io.spine.server.stand

import com.google.common.collect.ImmutableList
import com.google.protobuf.UInt32Value
import io.spine.base.FieldPath
import io.spine.base.fieldPath
import io.spine.client.Query
import io.spine.client.ResponseFormat
import io.spine.protobuf.pack
import io.spine.string.templateString
import io.spine.type.TypeName
import io.spine.validation.ConstraintViolation
import io.spine.validation.constraintViolation

/**
 * Validates the [Query] instances submitted to [Stand].
 *
 * @param typeRegistry The registry of the entity types that the `Stand` serves.
 * @param publicOnly Whether the query may target only `PUBLIC` entity states: `true` for
 *   the queries that come through the client API, `false` for the queries of the entities
 *   of the context of the `Stand`.
 */
internal class QueryValidator(
    typeRegistry: TypeRegistry,
    private val publicOnly: Boolean
) : AbstractTargetValidator<Query>(typeRegistry) {

    /**
     * Validates the request by the type-specific rules.
     *
     * A query cannot have a limit without ordering.
     *
     * @param request The request message to validate.
     * @return The violated rules, or an empty list if the request satisfies them.
     */
    override fun checkOwnRules(request: Query): ImmutableList<ConstraintViolation> {
        val format = request.format
        val limit = format.limit
        val orderByMissing = format.orderByCount == 0
        if (limit <= 0 || !orderByMissing) {
            return ImmutableList.of()
        }
        val violation = constraintViolation {
            message = templateString {
                withPlaceholders = "Query limit cannot be set without ordering."
            }
            typeName = TypeName.of(request).value()
            fieldPath = limitPath
            fieldValue = UInt32Value.of(limit).pack()
        }
        return ImmutableList.of(violation)
    }

    override fun isSupported(request: Query): Boolean {
        val target = request.target
        return typeRegistryContains(target) && (!publicOnly || isPublicState(target))
    }

    override fun errorMessage(request: Query): String {
        val targetType = getTypeOf(request.target)
        return "The query target type is not supported: ${targetType.typeName()}"
    }

    private companion object {

        /**
         * The path to the limit of the query results, `format.limit`.
         */
        val limitPath: FieldPath by lazy {
            fieldPath {
                fieldName += Query.getDescriptor()
                    .findFieldByNumber(Query.FORMAT_FIELD_NUMBER)
                    .name
                fieldName += ResponseFormat.getDescriptor()
                    .findFieldByNumber(ResponseFormat.LIMIT_FIELD_NUMBER)
                    .name
            }
        }
    }
}
