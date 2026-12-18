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
import io.spine.server.model.ReceptorRules;

@SuppressWarnings(ReceptorRules.SUPPRESSION_ID) // Tests check its receptors one by one.
public class InvalidProtectedSubscriber extends InvalidContractSubscriber {

    /**
     * This subscriber method is invalid because the superclass method is not a valid contract.
     */
    @Override
    @Subscribe
    protected void plainWrong(SigProjectCreated e) {
        // Do nothing.
    }
}
