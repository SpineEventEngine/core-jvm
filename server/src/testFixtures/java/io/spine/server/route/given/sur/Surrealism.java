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

import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableSet;

import java.util.Optional;
import java.util.Set;

/**
 * Provides utilities and some constants behind
 * the <a href="https://en.wikipedia.org/wiki/Surrealist_Manifesto">Surrealism Manifesto</a> story.
 */
public final class Surrealism {

    public static final ArtistName BRETON = name("André Breton");
    public static final ArtistName GOLL = name("Yvan Goll");

    private static final ImmutableMap<ArtistName, ArtistName> opponents = ImmutableMap.of(
            GOLL, BRETON
    );

    /** Prevents instantiation of this utility class. */
    private Surrealism() {
    }

    public static ArtistName name(String value) {
        return ArtistName
                .newBuilder()
                .setValue(value)
                .build();
    }

    static Optional<ArtistName> opponentOf(ArtistName name) {
        var opponent = opponents.get(name);
        return Optional.ofNullable(opponent);
    }

    static Set<ArtistName> allTheseGentlemen() {
        return ImmutableSet.<ArtistName>builder()
                .addAll(opponents.keySet())
                .addAll(opponents.values())
                .build();
    }
}
