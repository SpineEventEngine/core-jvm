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

package io.spine.server.event.model.given.reactor;

import com.google.common.collect.ImmutableList;
import io.spine.server.event.React;
import io.spine.test.reflect.ReflectRejections;
import io.spine.test.reflect.event.RefProjectCreated;

/**
 * Provides a method that accepts first parameter of wrong type.
 */
public class RcReturnRejectionIterable extends TestEventReactor {

    @React
    Iterable<ReflectRejections.InvalidProjectName> react(RefProjectCreated event) {
        return ImmutableList.of(
                ReflectRejections.InvalidProjectName
                        .newBuilder()
                        .setProjectId(event.getProjectId())
                        .build()
        );
    }
}
