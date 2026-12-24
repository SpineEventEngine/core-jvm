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

package io.spine.core;

import io.spine.protobuf.AnyPacker;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.type.ProtoTexts.shortDebugString;
import static io.spine.util.Exceptions.newIllegalArgumentException;

/**
 * Utilities for working with {@linkplain Ack acknowledgements}.
 */
public final class Acks {

    /** Prevents instantiation of this utility class. */
    private Acks() {
    }

    /**
     * Extracts the ID of the acknowledged command.
     *
     * @throws IllegalArgumentException
     *         if the acknowledgement does not contain a command ID
     */
    public static CommandId toCommandId(Ack ack) {
        checkNotNull(ack);
        var unpacked = AnyPacker.unpack(ack.getMessageId());
        if (!(unpacked instanceof CommandId commandId)) {
            throw newIllegalArgumentException(
                    "Unable to get a command ID from the acknowledgement: `%s`.",
                    shortDebugString(ack)
            );
        }
        return commandId;
    }
}
