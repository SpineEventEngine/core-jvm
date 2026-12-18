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

/**
 * A stage of processing the messages on the {@link Conveyor}.
 *
 * <p>During the processing, some of the conveyor messages may be delivered, removed or modified.
 */
abstract class Station {

    /**
     * A result telling there were no messages delivered and no errors observed.
     */
    private static final Result EMPTY_RESULT = new Result(0, DeliveryErrors.newBuilder()
                                                                           .build());

    /**
     * Processes the conveyor messages.
     *
     * @param conveyor
     *         the conveyor on which the messages are travelling
     * @return the processing result
     */
    abstract Result process(Conveyor conveyor);

    /**
     * Tells what the results of the processing at a particular station were.
     */
    static class Result {

        private final int deliveredCount;
        private final DeliveryErrors errors;

        Result(int count, DeliveryErrors errors) {
            deliveredCount = count;
            this.errors = errors;
        }

        /**
         * Tells how many messages were delivered during the processing at the station.
         */
        int deliveredCount() {
            return deliveredCount;
        }

        /**
         * Returns the errors that occurred during the delivery of the messages by the station,
         * if any.
         */
        DeliveryErrors errors() {
            return errors;
        }
    }

    /**
     * Returns an empty result with no errors.
     */
    static Result emptyResult() {
        return EMPTY_RESULT;
    }
}
