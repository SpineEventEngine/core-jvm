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

package io.spine.server.delivery;

import io.spine.server.projection.Projection;
import io.spine.server.projection.ProjectionRepository;

import java.util.List;
import java.util.concurrent.Callable;

import static com.google.common.truth.Truth.assertThat;
import static java.util.concurrent.Executors.newFixedThreadPool;

/**
 * Test-only routines to use when testing the catch-up and delivery API.
 */
public final class TestRoutines {

    private TestRoutines() {
    }

    public static <P extends Projection<String, ?, ?>> P
    findView(ProjectionRepository<String, P, ?> repo, String id) {
        var view = repo.find(id);
        assertThat(view).isPresent();
        return view.get();
    }

    public static void post(List<Callable<Object>> jobs, int threads) throws InterruptedException {
        var service = newFixedThreadPool(threads);
        service.invokeAll(jobs);
        var leftovers = service.shutdownNow();
        assertThat(leftovers).isEmpty();
    }
}
