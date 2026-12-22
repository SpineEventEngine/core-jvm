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

package io.spine.server.event;

import com.google.common.testing.NullPointerTester;
import io.spine.server.event.given.DelegatingEventDispatcherTestEnv.TeamCreatedDelegate;
import io.spine.server.type.EventClass;
import io.spine.test.event.EvTeamCreated;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.testing.DisplayNames.NOT_ACCEPT_NULLS;

@DisplayName("`DelegatingEventDispatcher` should")
class DelegatingEventDispatcherTest {

    @Test
    @DisplayName(NOT_ACCEPT_NULLS)
    void passNullToleranceCheck() {
        new NullPointerTester()
                .setDefault(EventDispatcherDelegate.class, new TeamCreatedDelegate())
                .testAllPublicStaticMethods(DelegatingEventDispatcher.class);
    }

    @Test
    @DisplayName("take the events of its delegate from every Bounded Context")
    void eventsOfEveryOrigin() {
        var dispatcher = DelegatingEventDispatcher.of(new TeamCreatedDelegate());

        assertThat(dispatcher.eventClasses())
                .isEqualTo(EventClass.setOf(EvTeamCreated.class));
        assertThat(dispatcher.takesEventsOfOtherContexts())
                .isTrue();
    }

    @Test
    @DisplayName("expose its delegate")
    void exposeDelegate() {
        var delegate = new TeamCreatedDelegate();
        var dispatcher = DelegatingEventDispatcher.of(delegate);

        assertThat(dispatcher.delegate())
                .isSameInstanceAs(delegate);
    }

    @Test
    @DisplayName("name the class of its delegate in its string form")
    void nameDelegateClass() {
        var dispatcher = DelegatingEventDispatcher.of(new TeamCreatedDelegate());

        assertThat(dispatcher.toString())
                .contains("=" + TeamCreatedDelegate.class.getCanonicalName());
    }

    @Test
    @DisplayName("let its delegate tell its identity and whether it dispatches events")
    @SuppressWarnings("ObjectToString") // The default string form is the expected identity.
    void delegateIdentity() {
        var delegate = new TeamCreatedDelegate();

        assertThat(delegate.identity())
                .containsExactly(delegate.toString());
        assertThat(delegate.dispatchesEvents())
                .isTrue();
    }
}
