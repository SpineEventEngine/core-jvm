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

package io.spine.server.delivery.given;

import com.google.protobuf.Timestamp;
import org.jspecify.annotations.Nullable;

import static com.google.common.base.Preconditions.checkNotNull;

/**
 * A description of what target to catch-up in tests and since when.
 */
public final class WhatToCatchUp {

    private final @Nullable String id;
    private final Timestamp sinceWhen;

    private WhatToCatchUp(String id, Timestamp sinceWhen) {
        this.id = id;
        this.sinceWhen = sinceWhen;
    }

    public static WhatToCatchUp catchUpOf(String id, Timestamp sinceWhen) {
        checkNotNull(id);
        return new WhatToCatchUp(id, sinceWhen);
    }

    public static WhatToCatchUp catchUpAll(Timestamp sinceWhen) {
        return new WhatToCatchUp(null, sinceWhen);
    }

    public @Nullable String id() {
        return id;
    }

    public boolean shouldCatchUpAll() {
        return null == id;
    }

    public Timestamp sinceWhen() {
        return sinceWhen;
    }
}
