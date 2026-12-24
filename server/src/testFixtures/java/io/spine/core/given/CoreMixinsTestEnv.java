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

package io.spine.core.given;

import com.google.protobuf.StringValue;
import io.spine.core.Command;
import io.spine.core.Event;
import io.spine.core.MessageId;
import io.spine.server.entity.rejection.StandardRejections;
import io.spine.test.mixin.command.MixinCreateProject;
import io.spine.testing.client.TestActorRequestFactory;
import io.spine.testing.server.TestEventFactory;

import static io.spine.base.Identifier.newUuid;
import static io.spine.protobuf.AnyPacker.pack;

public final class CoreMixinsTestEnv {

    /**
     * Prevents instantiation of this class.
     */
    private CoreMixinsTestEnv() {
    }

    public static MessageId messageId() {
        var event = event();
        return MessageId.newBuilder()
                .setId(pack(event.getId()))
                .setTypeName(event.typeName().value())
                .setVersion(event.getContext()
                                 .getVersion())
                .build();
    }

    public static Command command() {
        var factory = new TestActorRequestFactory(CoreMixinsTestEnv.class);
        var cmdMessage = MixinCreateProject.newBuilder()
                .setProjectId(newUuid().hashCode())
                .setName("A Project")
                .build();
        return factory.createCommand(cmdMessage);
    }

    public static Event event() {
        var factory = TestEventFactory.newInstance(CoreMixinsTestEnv.class);
        var msg = StandardRejections.EntityAlreadyDeleted.newBuilder()
                .setEntityId(
                        pack(StringValue.of("deleted-entity-id")))
                .build();
        return factory.createEvent(msg);
    }
}
