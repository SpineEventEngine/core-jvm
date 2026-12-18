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

import io.spine.base.EventMessage;
import io.spine.core.ContractFor;
import io.spine.model.contexts.projects.event.SigProjectStarted;
import io.spine.server.event.AbstractEventReactor;
import io.spine.server.event.React;

abstract class TestGenericContractReactor<E extends EventMessage> extends AbstractEventReactor {

    @ContractFor(handler = React.class)
    protected abstract SigProjectStarted covariantReactor(E e);
}
