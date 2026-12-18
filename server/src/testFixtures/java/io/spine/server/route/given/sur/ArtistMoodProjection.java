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

import io.spine.core.Subscribe;
import io.spine.server.projection.Projection;
import io.spine.server.route.given.sur.event.ArticlePublished;

import static io.spine.server.route.given.sur.ArtistMood.Mood.ANGER;
import static io.spine.server.route.given.sur.ArtistMood.Mood.CREATIVE;
import static io.spine.server.route.given.sur.Surrealism.opponentOf;

final class ArtistMoodProjection
        extends Projection<ArtistName, ArtistMood, ArtistMood.Builder> {

    /**
     * Changes the mood of the artist depending from the author of the published article.
     *
     * <p>If the published article is from this artist, he gets creative.
     * If the article is from the opponent he gets angry.
     * If nothing of these, the mood does not change.
     */
    @Subscribe
    void on(ArticlePublished event) {
        var self = id();
        builder().setName(self);
        var author = event.getAuthor();
        if (self.equals(author)) {
            builder().setMood(CREATIVE);
        } else {
            var opponent = opponentOf(author);
            if (opponent.isPresent()) {
                if (self.equals(opponent.get())) {
                    builder().setMood(ANGER);
                }
            }
        }
    }
}
