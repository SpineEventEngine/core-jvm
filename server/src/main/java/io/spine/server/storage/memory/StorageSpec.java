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

package io.spine.server.storage.memory;

import com.google.common.base.MoreObjects;
import io.spine.core.BoundedContextName;
import io.spine.type.TypeName;

import java.io.Serializable;
import java.util.Objects;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.util.Preconditions2.checkNotDefaultArg;

/**
 * Attributes for accessing in-memory storage over in-process gRPC.
 *
 * @param <I> the type of entity identifiers used by the storage
 * @deprecated The framework does not use this class. It will be removed.
 */
@Deprecated
public final class StorageSpec<I> implements Serializable {

    private static final long serialVersionUID = 1L;
    
    @SuppressWarnings("DuplicateStringLiteralInspection") // Such a popular noun!
    private static final String FLD_BOUNDED_CONTEXT_NAME = "context";
    private static final String FLD_ENTITY_STATE_TYPE = "entityStateType";
    private static final String FLD_ID_CLASS = "idClass";

    private final BoundedContextName context;
    private final TypeName entityStateType;
    private final Class<I> idClass;

    public static <I>
    StorageSpec<I> of(BoundedContextName context, TypeName entityStateType, Class<I> idClass) {
        checkNotDefaultArg(context);
        checkNotNull(entityStateType);
        checkNotNull(idClass);
        return new StorageSpec<>(context, entityStateType, idClass);
    }

    private StorageSpec(BoundedContextName context, TypeName entityStateType, Class<I> idClass) {
        this.context = context;
        this.entityStateType = entityStateType;
        this.idClass = idClass;
    }

    /**
     * Obtains the name of the context served by the storage.
     */
    public BoundedContextName context() {
        return context;
    }

    /**
     * Obtains the name of the entity state type.
     */
    public TypeName entityStateType() {
        return entityStateType;
    }

    /**
     * Obtains the class of identifiers used by the storage.
     */
    public Class<I> idClass() {
        return idClass;
    }

    @Override
    public int hashCode() {
        return Objects.hash(context, entityStateType);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (obj == null || getClass() != obj.getClass()) {
            return false;
        }
        var other = (StorageSpec<?>) obj;
        return Objects.equals(this.context, other.context)
                && Objects.equals(this.entityStateType, other.entityStateType);
    }

    @Override
    public String toString() {
        return MoreObjects.toStringHelper(this)
                          .add(FLD_BOUNDED_CONTEXT_NAME, context)
                          .add(FLD_ENTITY_STATE_TYPE, entityStateType.value())
                          .add(FLD_ID_CLASS, idClass.getName())
                          .toString();
    }
}
