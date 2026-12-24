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

import io.spine.base.CommandMessage;
import io.spine.server.type.EventEnvelope;
import io.spine.server.type.given.GivenEvent;
import io.spine.testing.core.given.GivenUserId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.core.TypeUrlFields.typeNameIn;
import static io.spine.protobuf.AnyPacker.pack;
import static io.spine.server.event.EventFactory.on;

/**
 * Extra tests for {@link Signal}s.
 *
 * <p>The main test suite for {@code Signal}s is located in the {@code core} module. This test suite
 * only hosts tests which rely on the components from the {@code server} module.
 */
@DisplayName("`Signal` also should")
class SignalTest {

    @Test
    @DisplayName("produce correct origin")
    void produceOrigin() {
        var originalEvent = GivenEvent.arbitrary();
        var producerEntityId = GivenUserId.generated();
        var factory = on(EventEnvelope.of(originalEvent), pack(producerEntityId));
        var derivativeEvent = factory.createEvent(GivenEvent.message(), null);
        var origin = derivativeEvent.getContext().getPastMessage();
        assertThat(origin.getMessage())
                .isEqualTo(originalEvent.messageId());
        var grandOrigin = origin.getGrandOrigin();
        var grandOriginType = typeNameIn(grandOrigin.getMessage()
                                                    .getTypeName());
        assertThat(grandOriginType.toJavaClass())
                .isAssignableTo(CommandMessage.class);
        assertThat(grandOrigin.hasGrandOrigin())
                .isFalse();
    }
}
