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

package io.spine.server.storage.memory;

import io.spine.server.entity.EntityRecord;
import io.spine.test.storage.StgProjectId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

import static com.google.common.collect.Lists.newArrayListWithExpectedSize;
import static com.google.common.collect.Sets.newHashSetWithExpectedSize;
import static java.util.concurrent.Executors.newFixedThreadPool;
import static org.junit.jupiter.api.Assertions.assertEquals;

@DisplayName("`MultiTenantStorage` should")
class MultiTenantStorageTest {

    private static final boolean IS_MULTI_TENANT = false;

    private MultiTenantStorage<TenantRecords<StgProjectId, EntityRecord>> multiTenantStorage;

    @BeforeEach
    void setUp() {
        multiTenantStorage = new MultiTenantStorage<>(IS_MULTI_TENANT) {
            @Override
            TenantRecords<StgProjectId, EntityRecord> createSlice() {
                return new TenantRecords<>();
            }
        };
    }

    @Test
    @DisplayName("return same slice within single tenant and multi-tenant environment")
    void returnSameSlice()
            throws InterruptedException, ExecutionException {
        var numberOfTasks = 1000;
        Collection<Callable<TenantRecords<StgProjectId, EntityRecord>>> tasks =
                newArrayListWithExpectedSize(numberOfTasks);

        for (var i = 0; i < numberOfTasks; i++) {
            tasks.add(() -> {
                var storage = multiTenantStorage.currentSlice();
                return storage;
            });
        }

        var futures = executeInMultithreadedEnvironment(tasks);
        var tenantRecords = convertFuturesToSetOfCompletedResults(futures);

        var expected = 1;
        assertEquals(expected, tenantRecords.size());
    }

    private static <R> Set<R> convertFuturesToSetOfCompletedResults(List<Future<R>> futures)
            throws ExecutionException, InterruptedException {
        Set<R> tenantRecords = newHashSetWithExpectedSize(futures.size());
        for (var future : futures) {
            tenantRecords.add(future.get());
        }
        return tenantRecords;
    }

    private static <R> List<Future<R>>
    executeInMultithreadedEnvironment(Collection<Callable<R>> tasks) throws InterruptedException {
        var executor = newFixedThreadPool(
                Runtime.getRuntime().availableProcessors() * 2);
        var futures = executor.invokeAll(tasks);
        return futures;
    }
}
