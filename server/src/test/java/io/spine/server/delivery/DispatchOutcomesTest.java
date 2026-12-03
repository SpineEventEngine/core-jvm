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

import com.google.common.testing.NullPointerTester;
import io.spine.core.MessageId;
import io.spine.server.dispatch.DispatchOutcomes;
import io.spine.server.model.ModelClass;
import io.spine.server.model.given.filter.ProjectTasksProjection;
import io.spine.server.type.CommandEnvelope;
import io.spine.server.type.EventEnvelope;
import io.spine.testing.UtilityClassTest;
import org.junit.jupiter.api.DisplayName;

import static io.spine.server.dispatch.given.Given.commandEnvelope;
import static io.spine.server.dispatch.given.Given.eventEnvelope;
import static io.spine.server.entity.model.EntityClass.asEntityClass;

@DisplayName("`DispatchOutcomes` should")
class DispatchOutcomesTest extends UtilityClassTest<DispatchOutcomes> {

    DispatchOutcomesTest() {
        super(DispatchOutcomes.class);
    }

    @Override
    protected void configure(NullPointerTester tester) {
        super.configure(tester);
        tester.setDefault(MessageId.class, MessageId.getDefaultInstance())
              .setDefault(EventEnvelope.class, eventEnvelope())
              .setDefault(CommandEnvelope.class, commandEnvelope())
              .setDefault(ModelClass.class, asEntityClass(ProjectTasksProjection.class));
    }
}
