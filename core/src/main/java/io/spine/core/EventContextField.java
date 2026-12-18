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

import io.spine.base.Field;
import io.spine.base.SubscribableField;

/**
 * A subscribable field of an event context.
 *
 * <p>When such field is specified to a subscription filter, the {@code "context."} prefix will be
 * automatically appended to the field path, allowing one to distinguish between event context and
 * event message filters when sending the request to the server side.
 */
public class EventContextField extends SubscribableField {

    public EventContextField(Field field) {
        super(field);
    }
}
