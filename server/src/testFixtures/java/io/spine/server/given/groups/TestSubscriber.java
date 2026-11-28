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

package io.spine.server.given.groups;

import io.spine.core.Subscribe;
import io.spine.server.event.AbstractEventSubscriber;
import io.spine.server.given.organizations.Organization;

import java.util.Optional;

/**
 * A test entity state subscriber.
 */
public final class TestSubscriber extends AbstractEventSubscriber {

    private Group domestic;
    private Organization external;

    @Subscribe
    void domestic(Group group) {
        this.domestic = group;
    }

    @Subscribe
    void external(Organization organization) {
        this.external = organization;
    }

    public Optional<Group> domestic() {
        return Optional.ofNullable(domestic);
    }

    public Optional<Organization> external() {
        return Optional.ofNullable(external);
    }
}
