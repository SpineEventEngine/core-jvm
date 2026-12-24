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

import io.spine.annotation.SPI;
import io.spine.server.NodeId;

/**
 * A controlling monitor of an {@link Delivery Inbox Delivery} process.
 *
 * <p>In some cases when a funnel-like {@code Entity} (e.g. some projection of a business report
 * subscribed to half of the domain events) has a lot of messages in its {@code Inbox},
 * the delivery process may be slowed down for other targets in the same shard, while
 * all the messages are being dispatched to the "busy" {@code Entity}. Depending on the number
 * of messages to deliver, it may take a lot of time.
 *
 * <p>Environments such as Google AppEngine Standard imply restrictions on the duration of the
 * request processing. Therefore, it may be necessary to stop the message delivery for this shard
 * at some point, and re-schedule the shard processing again by sending another request and
 * thus resetting the processing clock.
 */
@SPI
public class DeliveryMonitor {

    private static final DeliveryMonitor ALWAYS_CONTINUE = new DeliveryMonitor();

    /**
     * Determines if the delivery execution should be continued after the given stage is completed.
     *
     * <p>If {@code false} is returned, the ongoing delivery run for the served shard will be
     * stopped at this application node. The node will release the previously
     * {@linkplain ShardedWorkRegistry#pickUp(ShardIndex, NodeId) picked up} shard.
     *
     * <p>To trigger the new delivery processing for this shard, use
     * {@linkplain Delivery#deliverMessagesFrom(ShardIndex)
     * Delivery.deliverMessagesFrom(ShardIndex)}.
     *
     * <p>This method is called synchronously, meaning that the delivery process will not
     * resume until a value is returned from this method call.
     *
     * @param stage
     *         the stage of delivery which has ended
     * @return {@code true} to continue the delivery, {@code false} to stop
     * @implNote The default implementation stops the execution once there were zero
     *         messages {@linkplain DeliveryStage#getMessagesDelivered() delivered in
     *         the given stage}.
     */
    public boolean shouldContinueAfter(DeliveryStage stage) {
        return true;
    }

    /**
     * Called once some delivery process has completed and the corresponding shard
     * has been released.
     *
     * <p>The descendants may override this method to understand when it is safe to pick up
     * the corresponding shard again. Another usage scenario is calculation of the message delivery
     * throughput.
     *
     * @param stats
     *         the statistics of the performed delivery
     */
    @SuppressWarnings({"WeakerAccess" /* Part of public API. */, "unused"})
    public void onDeliveryCompleted(DeliveryStats stats) {
        // Do nothing.
    }

    /**
     * Called after the delivery processed has picked up the shard with the specified index
     * and before any of the messages to deliver were read from the storage.
     *
     * @param index
     *         the index of the shard, the delivery from which has been started
     */
    @SuppressWarnings({"WeakerAccess" /* Part of public API. */, "unused"})
    public void onDeliveryStarted(ShardIndex index) {
        // Do nothing.
    }

    /**
     * A callback invoked if the signal transmitted via given message
     * is handled by the respective receptor with failure.
     *
     * <p>Returns an action to take in relation to the failure.
     *
     * <p>By default, this callback returns an action that
     * marks the message as {@linkplain InboxMessageStatus#DELIVERED delivered}.
     *
     * <p>See {@link FailedReception} for more pre-defined actions.
     *
     * @param reception
     *         the details on failed reception
     */
    @SuppressWarnings("WeakerAccess" /* Part of public API. */)
    public FailedReception.Action onReceptionFailure(FailedReception reception) {
        return reception.markDelivered();
    }

    /**
     * Called if an {@code Exception} occurred when the {@code Delivery} attempted
     * to pick up a shard.
     *
     * <p>Please note, this callback is <em>not</em> invoked in case the shard cannot be picked up
     * if it's already picked up by another worker. It is so, because such a use case is a part
     * of normal flow, and thus does not provoke a {@code RuntimeException}.
     *
     * <p>Returns an action to take in relation to the failure.
     *
     * <p>By default this callback returns an {@code Action} that propagates
     * the occurred exception.
     *
     * @param failure
     *         contains information about the occurred failure, and gives access to
     *         predefined {@code Action}s to handle the error
     */
    @SuppressWarnings("WeakerAccess" /* Part of public API. */)
    public FailedPickUp.Action onShardPickUpFailure(RuntimeFailure failure) {
        return failure.propagate();
    }

    /**
     * Called if {@code Delivery} could not pick up a shard because it was already picked up
     * by another worker.
     *
     * <p>Returns an action to take in relation to the failure.
     *
     * <p>By default this callback returns an Action that does nothing. This means that
     * an empty {@code Optional} will be returned from the {@code deliverMessagesFrom()} method.
     *
     * @param failure
     *         contains information about the worker who owns the session and gives access
     *         to predefined {@code Action}s to handle the error
     */
    @SuppressWarnings("WeakerAccess" /* Part of public API. */)
    public FailedPickUp.Action onShardAlreadyPicked(AlreadyPickedUp failure) {
        return failure.doNothing();
    }

    /**
     * Returns an instance of {@code DeliveryMonitor} that always says to continue.
     */
    static DeliveryMonitor alwaysContinue() {
        return ALWAYS_CONTINUE;
    }
}
