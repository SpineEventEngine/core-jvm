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

package io.spine.server.transport.memory;

import com.google.common.testing.NullPointerTester;
import io.spine.server.transport.ChannelId;
import io.spine.server.transport.TransportFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

@DisplayName("`InMemoryTransportFactory` should")
class InMemoryTransportFactoryTest {

    private TransportFactory transportFactory;

    @BeforeEach
    void createInstance() {
        transportFactory = InMemoryTransportFactory.newInstance();
    }

    @Test
    @DisplayName("reject requests when closed")
    void closing() throws Exception {
        transportFactory.close();

        assertThrows(
                IllegalStateException.class, () ->
                transportFactory.createPublisher(ChannelId.getDefaultInstance())
        );
    }

    @Test
    @DisplayName("reject null arguments")
    void nulls() {
        new NullPointerTester().testAllPublicInstanceMethods(transportFactory);
    }
}
