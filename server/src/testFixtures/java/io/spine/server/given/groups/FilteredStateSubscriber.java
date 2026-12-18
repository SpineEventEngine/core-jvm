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

package io.spine.server.given.groups;

import io.spine.core.Subscribe;
import io.spine.core.Where;
import io.spine.server.event.AbstractSubscriber;
import io.spine.server.given.organizations.Organization;
import io.spine.server.model.ReceptorRules;

import static io.spine.testing.Testing.halt;

/**
 * This class declares invalid subscriber because filtering of states is not allowed.
 */
@SuppressWarnings(ReceptorRules.SUPPRESSION_ID) // Tests check the runtime error.
public class FilteredStateSubscriber extends AbstractSubscriber {

    @Subscribe
    void on(@Where(field = "head.value", equals = "42") // <-- Error here. Shouldn't have a filter.
            Organization organization) {
        halt();
    }
}
