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

package io.spine.server.model.handler.given;

import io.spine.core.Subscribe;
import io.spine.model.contexts.projects.event.SigProjectCreated;

public final class ValidProtectedSubscriber extends TestContractSubscriber {

    /**
     * This subscriber method is valid, despite being {@code protected}, since it overrides a method
     * from a superclass.
     */
    @Subscribe
    @Override
    protected void overridingProtected(SigProjectCreated e) {
        // Do nothing.
    }
}
