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

import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * A delivery action that does nothing but stores the messages that are passed to it.
 */
public final class MemoizingAction implements DeliveryAction {

    private @Nullable List<InboxMessage> passedMessages;

    /**
     * Creates an empty action, which has not yet stored anything.
     */
    static MemoizingAction empty() {
        return new MemoizingAction();
    }

    @SuppressWarnings("AssignmentOrReturnOfFieldWithMutableType")   // intentionally.
    @Override
    public DeliveryErrors executeFor(List<InboxMessage> messages) {
        passedMessages = messages;
        return DeliveryErrors.newBuilder()
                             .build();
    }

    /**
     * Returns the passed messages as-is.
     *
     * <p>Returns {@code null}, if the action has never been called.
     */
    @SuppressWarnings("AssignmentOrReturnOfFieldWithMutableType")   // intentionally.
    @Nullable List<InboxMessage> passedMessages() {
        return passedMessages;
    }
}
