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

import com.google.common.collect.ImmutableList;

import static com.google.common.collect.ImmutableList.toImmutableList;

/**
 * A station that supplies the {@link DeliveryRunInfo} to certain events being dispatched
 * to {@link ShardMaintenanceProcess}.
 */
final class MaintenanceStation extends Station {

    private final UpdateShardProcessingEvents job;
    private final ImmutableList<CatchUp> finalizingCatchUps;

    /**
     * Creates a station with this delivery run-time information and initializes itself by searching
     * for the matching catch-up jobs.
     */
    MaintenanceStation(DeliveryRunInfo runInfo) {
        super();
        this.job = new UpdateShardProcessingEvents(runInfo);
        this.finalizingCatchUps = findFinalizingCatchUps(runInfo);
    }

    /**
     * Updates the {@code ShardProcessingRequested} events by setting
     * the current {@link DeliveryRunInfo} into each, if there is at least one
     * {@code CatchUp} job in {@link CatchUpStatus#FINALIZING FINALIZING} status.
     *
     * <p>The updated messages are put back into the conveyor and later they are delivered
     * via {@link LiveDeliveryStation}.
     *
     * @param conveyor
     *         the conveyor on which the messages are travelling
     * @return an empty result, as no messages are ever delivered.
     */
    @Override
    Result process(Conveyor conveyor) {
        if (finalizingCatchUps.isEmpty()) {
            return emptyResult();
        }
        conveyor.updateWith(job);
        return emptyResult();
    }

    private static ImmutableList<CatchUp> findFinalizingCatchUps(DeliveryRunInfo runInfo) {
        var jobs = runInfo.getCatchUpJobList();
        var finalizingJobs = jobs.stream()
                .filter((job) -> job.getStatus() == CatchUpStatus.FINALIZING)
                .collect(toImmutableList());
        return finalizingJobs;
    }
}
