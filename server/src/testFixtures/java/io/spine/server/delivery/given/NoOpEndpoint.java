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

import io.spine.base.Identifier;
import io.spine.core.MessageId;
import io.spine.server.delivery.MessageEndpoint;
import io.spine.server.dispatch.DispatchOutcome;
import io.spine.server.entity.Repository;
import io.spine.server.type.CommandEnvelope;

import static io.spine.server.dispatch.DispatchOutcomes.successfulOutcome;
import static io.spine.testing.TestValues.nullRef;

public class NoOpEndpoint implements MessageEndpoint<String, CommandEnvelope> {

    @Override
    public DispatchOutcome dispatchTo(String targetId) {
        var id = MessageId.newBuilder()
                .setId(Identifier.pack(targetId))
                .build();
        return successfulOutcome(id);
    }

    @Override
    public void onDuplicate(String target, CommandEnvelope envelope) {
        // do nothing.
    }

    @Override
    public Repository<String, ?> repository() {
        return nullRef();
    }
}
