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

import io.spine.annotation.Internal;
import io.spine.string.Stringifiers;

import java.io.Serial;

import static java.lang.String.format;

/**
 * Thrown if there is an attempt to mark a message put to {@code Inbox} with a label, which was
 * not added for the {@code Inbox} instance.
 */
@Internal
public class LabelNotFoundException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final InboxLabel label;
    private final InboxId inboxId;

    /**
     * Creates an instance for the given {@code Inbox} ID and the label.
     */
    LabelNotFoundException(InboxId id, InboxLabel label) {
        super();
        this.label = label;
        this.inboxId = id;
    }

    @Override
    public String getMessage() {
        return format("Inbox %s has no available label %s",
                      Stringifiers.toString(inboxId), label);
    }
}
