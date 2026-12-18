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

package io.spine.server.route.given.sur;

import com.google.errorprone.annotations.OverridingMethodsMustInvokeSuper;
import io.spine.server.projection.ProjectionRepository;
import io.spine.server.route.EventRoute;
import io.spine.server.route.EventRouting;
import io.spine.server.route.StateUpdateRouting;
import io.spine.server.route.given.sur.event.ArticlePublished;

import static io.spine.server.route.given.sur.Surrealism.allTheseGentlemen;
import static io.spine.server.route.given.sur.Surrealism.opponentOf;

public class ArtistMoodRepo
        extends ProjectionRepository<ArtistName, ArtistMoodProjection, ArtistMood> {

    @OverridingMethodsMustInvokeSuper
    @Override
    protected void setupEventRouting(EventRouting<ArtistName> routing) {
        super.setupEventRouting(routing);
        routing.route(ArticlePublished.class,
                      (event, context) -> allTheseGentlemen());
    }

    @Override
    protected void setupStateRouting(StateUpdateRouting<ArtistName> routing) {
        super.setupStateRouting(routing);
        routing.route(ArtistMood.class, (mood, context) -> {
            var opponent = opponentOf(mood.getName());
            return opponent.map(EventRoute::withId)
                           .orElseGet(EventRoute::noTargets);
        });
    }
}
