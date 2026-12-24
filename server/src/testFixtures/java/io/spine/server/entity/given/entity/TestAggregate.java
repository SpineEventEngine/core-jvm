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

package io.spine.server.entity.given.entity;

import io.spine.server.aggregate.Aggregate;
import io.spine.server.entity.given.Given;
import io.spine.server.test.shared.EmptyAggregate;

import static io.spine.base.Identifier.newUuid;

// TODO:2018-07-25:vladyslav.lubenskyi: https://github.com/SpineEventEngine/core-java/issues/788
// Figure out a way not to use Aggregate here.
public class TestAggregate
        extends Aggregate<String, EmptyAggregate, EmptyAggregate.Builder> {

    public TestAggregate(String id) {
        super(id);
    }

    public static TestAggregate copyOf(TestAggregate entity) {
        var result =
                Given.aggregateOfClass(TestAggregate.class)
                     .withId(entity.id())
                     .withState(entity.state())
                     .modifiedOn(entity.whenModified())
                     .withVersion(entity.version()
                                        .getNumber())
                     .build();
        return result;
    }

    public static TestAggregate withState() {
        var id = newUuid();
        var state = EmptyAggregate.newBuilder()
                .setId(id)
                .build();
        var result =
                Given.aggregateOfClass(TestAggregate.class)
                     .withId(id)
                     .withState(state)
                     .withVersion(3)
                     .build();
        return result;
    }
}
