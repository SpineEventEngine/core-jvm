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

package io.spine.server.delivery;

import io.spine.base.Identifier;
import io.spine.client.EntityId;
import io.spine.string.Stringifiers;
import io.spine.type.TypeName;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.base.Identifier.pack;

/**
 * Utilities for working with {@linkplain io.spine.server.delivery.InboxId inbox identifiers}.
 */
final class InboxIds {

    /** Prevents instantiation of this utility class. */
    private InboxIds() {
    }

    /**
     * Obtains the inbox ID from the given entity ID.
     *
     * @param id
     *         the ID of the entity
     * @param entityType
     *         the name of the type of the entity state
     * @param <T>
     *         the type of the ID class
     * @return the {@link InboxId}
     */
    static <T> InboxId wrap(T id, TypeName entityType) {
        checkNotNull(id);
        checkNotNull(entityType);

        var entityId = EntityId.newBuilder()
                .setId(pack(id))
                .build();
        var inboxId = InboxId.newBuilder()
                .setEntityId(entityId)
                .setTypeName(entityType.value())
                .build();
        return inboxId;
    }

    /**
     * Obtains the entity ID from the given {@link InboxId}.
     *
     * @param inboxId
     *         the ID of the inbox
     * @return the extracted entity ID
     */
    static Object unwrap(InboxId inboxId) {
        checkNotNull(inboxId);
        var idValue = inboxId.getEntityId().getId();
        var unpackedId = Identifier.unpack(idValue);
        return unpackedId;
    }

    /**
     * Creates a new {@code InboxSignalId}.
     *
     * @param targetId
     *         the ID of the target to which the signal is dispatched
     * @param uuid
     *         the UUID of the signal
     * @return the new instance of {@code InboxSignalId}
     */
    static InboxSignalId newSignalId(Object targetId, String uuid) {
        checkNotNull(targetId);
        checkNotNull(uuid);

        var rawValue = uuid + '@' + Stringifiers.toString(targetId);
        var result = InboxSignalId.newBuilder()
                .setValue(rawValue)
                .build();
        return result;
    }
}
