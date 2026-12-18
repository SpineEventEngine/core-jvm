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

package io.spine.server.transport;

/**
 * The hub of {@link Publisher}s.
 *
 * <p>Creates and manages the existing publisher channels born
 * in the given {@linkplain TransportFactory}.
 */
public class PublisherHub extends ChannelHub<Publisher> {

    public PublisherHub(TransportFactory transportFactory) {
        super(transportFactory);
    }

    @Override
    protected Publisher newChannel(ChannelId channelId) {
        return transportFactory().createPublisher(channelId);
    }
}
