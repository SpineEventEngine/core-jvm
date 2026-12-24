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

package io.spine.testing.server.blackbox;

import io.spine.annotation.VisibleForTesting;
import io.spine.base.Time;
import io.spine.core.TenantId;
import io.spine.core.UserId;
import io.spine.testing.client.TestActorRequestFactory;
import io.spine.time.ZoneId;
import io.spine.time.ZoneIds;
import org.jspecify.annotations.Nullable;

import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.validation.Validate.check;

/**
 * A factory of test actor request factories.
 */
@VisibleForTesting
final class Actor {

    private static final Actor defaultActor = from(
            UserId.newBuilder()
                  .setValue(BlackBox.class.getName())
                  .build()
    );

    private final UserId id;
    private final ZoneId zoneId;

    private Actor(UserId id, @Nullable ZoneId zoneId) {
        this.id = id;
        this.zoneId = zoneId == null
                ? ZoneIds.of(Time.currentTimeZone())
                : zoneId;
    }

    /** Obtains the default actor. */
    static Actor defaultActor() {
        return defaultActor;
    }

    /** Creates a new actor with the given actor ID and the default time zone. */
    static Actor from(UserId userId) {
        checkUser(userId);
        return new Actor(userId, null);
    }

    /** Creates a copy of this actor with the passed time zone. */
    Actor in(ZoneId zone) {
        checkZone(zone);
        return new Actor(this.id, zone);
    }

    /** Creates a copy of this actor with the passed user ID. */
    Actor withId(UserId id) {
        checkUser(id);
        return new Actor(id, this.zoneId);
    }

    private static void checkUser(UserId userId) {
        checkNotNull(userId);
        check(userId);
    }

    private static void checkZone(ZoneId zone) {
        checkNotNull(zone);
        check(zone);
    }

    /** Creates a new factory for requests of the single tenant. */
    TestActorRequestFactory requests() {
        return new TestActorRequestFactory(null, id, zoneId);
    }

    /** Creates a new factory for requests of the given tenant. */
    TestActorRequestFactory requestsFor(TenantId tenant) {
        checkNotNull(tenant);
        check(tenant);
        return new TestActorRequestFactory(tenant, id, zoneId);
    }
}
