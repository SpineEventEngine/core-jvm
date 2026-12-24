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

package io.spine.server.bc.given;

import com.google.common.collect.Lists;
import io.spine.core.CommandContext;
import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.test.bc.SecretProject;
import io.spine.test.bc.command.BcStartProject;
import io.spine.test.bc.event.BcProjectStarted;

import java.util.List;

class SecretProjectAggregate
        extends Aggregate<String, SecretProject, SecretProject.Builder> {
    private SecretProjectAggregate(String id) {
        super(id);
    }

    @Assign
    List<BcProjectStarted> handle(BcStartProject cmd, CommandContext ctx) {
        return Lists.newArrayList();
    }
}
