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

package io.spine.server.delivery.given;

import com.google.common.collect.ImmutableSet;
import com.google.common.collect.Maps;
import com.google.errorprone.annotations.OverridingMethodsMustInvokeSuper;
import io.spine.core.Subscribe;
import io.spine.server.projection.Projection;
import io.spine.server.projection.ProjectionRepository;
import io.spine.server.route.EventRouting;
import io.spine.test.delivery.DTaskAssigned;
import io.spine.test.delivery.DTaskCreated;
import io.spine.test.delivery.DTaskView;

import java.util.Map;

public class TaskView extends Projection<String, DTaskView, DTaskView.Builder> {

    private static final Map<String, DTaskCreated> creationEvents = Maps.newConcurrentMap();

    /**
     * If set to {@code true}, prohibits to handle {@code DTaskAssigned} before
     * the corresponding {@code DTaskCreated} is handled.
     */
    private static boolean strictMode = true;

    @Subscribe
    void to(DTaskCreated event) {
        var rawId = event.getId();
        creationEvents.put(rawId, event);
        builder().setId(rawId);
    }

    @Subscribe
    void to(DTaskAssigned event) {
        var rawId = event.getId();
        if (strictMode && !creationEvents.containsKey(rawId)) {
            throw new IllegalStateException("`DTaskCreated` event was" +
                                                    " not dispatched before `DTaskAssigned`.");
        }
        builder().setAssignee(event.getAssignee());
    }

    /**
     * Clears the knowledge of previously received events.
     *
     * <p>Such a reset may be necessary if projections of this kind are used
     * in more than a single test run.
     */
    public static synchronized void clearCache() {
        creationEvents.clear();
    }

    /**
     * Enables the strict mode, which prevents {@code DTaskAssigned} handling before
     * the corresponding {@code DTaskCreated} is handled.
     */
    public static synchronized void enableStrictMode() {
        strictMode = true;
    }

    /**
     * Disables the strict mode.
     *
     * <p>When disabled, {@code DTaskAssigned} and {@code DTaskCreated} events may be handled
     * in any order.
     */
    public static synchronized void disableStrictMode() {
        strictMode = false;
    }

    public static class Repository extends ProjectionRepository<String, TaskView, DTaskView> {

        @OverridingMethodsMustInvokeSuper
        @Override
        protected void setupEventRouting(EventRouting<String> routing) {
            super.setupEventRouting(routing);
            routing.route(DTaskCreated.class, (message, context) ->
                    ImmutableSet.of(message.getId())
            );
            routing.route(DTaskAssigned.class, (message, context) ->
                    ImmutableSet.of(message.getId())
            );
        }
    }
}
