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

import io.spine.core.CommandContext;
import io.spine.protobuf.AnyPacker;
import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.server.route.given.sur.command.PublishArticle;
import io.spine.server.route.given.sur.event.ArticlePublished;

public final class MagazineAggregate extends Aggregate<String, Magazine, Magazine.Builder> {

    @Assign
    ArticlePublished handle(PublishArticle cmd, CommandContext ctx) {

        var event = ArticlePublished
                .newBuilder()
                .setMagazineName(id())
                .setAuthor(author(cmd, ctx))
                .setArticle(cmd.getArticle())
                .build();
        builder().setName(id())
                 .addArticle(event.getArticle());
        return event;
    }

    ArtistName author(PublishArticle cmd, CommandContext ctx) {
        var article = AnyPacker.unpack(cmd.getArticle());
        if (article instanceof Manifesto manifesto) {
            return manifesto.getAuthor();
        }

        return ArtistName.newBuilder()
                .setValue(ctx.actor().getValue())
                .build();
    }
}
