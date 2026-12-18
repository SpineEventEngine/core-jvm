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

package io.spine.test.client;

import io.spine.client.given.TaskAggregate;
import io.spine.server.BoundedContext;
import io.spine.server.BoundedContextBuilder;
import io.spine.test.client.users.Context;

/**
 * Configures Bounded Context for the purpose of {@link io.spine.client.ClientSpec}.
 */
public final class ClientTestContext {

    private static final String TASKS_NAME = "Test Tasks";

    /** Prevents instantiation of this configuration class. */
    private ClientTestContext() {
    }

    public static BoundedContextBuilder users() {
        return Context.builder();
    }

    public static BoundedContextBuilder tasks() {
        return BoundedContext.singleTenant(TASKS_NAME)
                             .add(TaskAggregate.class);
    }
}
