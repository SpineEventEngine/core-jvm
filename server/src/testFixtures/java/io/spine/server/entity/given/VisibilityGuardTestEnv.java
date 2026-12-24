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

package io.spine.server.entity.given;

import io.spine.server.aggregate.Aggregate;
import io.spine.server.aggregate.AggregateRepository;
import io.spine.test.entity.FullAccessAggregate;
import io.spine.test.entity.HiddenAggregate;
import io.spine.test.entity.SubscribableAggregate;

public class VisibilityGuardTestEnv {

    /** Prevent instantiation of this utility class. */
    private VisibilityGuardTestEnv() {
    }

    static class Exposed
            extends Aggregate<Long, FullAccessAggregate, FullAccessAggregate.Builder> {
    }

    public static class ExposedRepository
            extends AggregateRepository<Long, Exposed, FullAccessAggregate> {
        public ExposedRepository() {
            super();
        }
    }

    static class Subscribable
            extends Aggregate<Long, SubscribableAggregate, SubscribableAggregate.Builder> {
    }

    public static class SubscribableRepository
            extends AggregateRepository<Long, Subscribable, SubscribableAggregate> {
        public SubscribableRepository() {
            super();
        }
    }

    static class Hidden extends Aggregate<String, HiddenAggregate, HiddenAggregate.Builder> {
    }

    public static class HiddenRepository
            extends AggregateRepository<String, Hidden, HiddenAggregate> {
        public HiddenRepository() {
            super();
        }
    }
}
