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

package io.spine.testing.client.grpc.given;

import io.spine.server.command.Assign;
import io.spine.server.procman.ProcessManager;
import io.spine.testing.client.grpc.Table;
import io.spine.testing.client.grpc.TableSide;
import io.spine.testing.client.grpc.command.Ping;
import io.spine.testing.client.grpc.event.Pong;

import static com.google.common.base.Preconditions.checkArgument;
import static io.spine.testing.client.grpc.TableSide.LEFT;
import static io.spine.testing.client.grpc.TableSide.RIGHT;
import static io.spine.testing.client.grpc.TableSide.SIDE_UNDEFINED;

/**
 * Process manager that handles the {@link io.spine.testing.client.grpc.command.Ping Ping}
 * command generating the {@link io.spine.testing.client.grpc.event.Pong Pong} event.
 */
final class GameProcess extends ProcessManager<Integer, Table, Table.Builder> {

    private GameProcess(Integer id) {
        super(id);
    }

    @Assign
    Pong handle(Ping command) {
        builder().setNumber(command.getTable());
        return Pong.newBuilder()
                   .setTable(command.getTable())
                   .setSide(opposite(command.getSide()))
                   .build();
    }

    private static TableSide opposite(TableSide side) {
        checkArgument(side != SIDE_UNDEFINED);
        return (side == LEFT) ? RIGHT : LEFT;
    }
}
