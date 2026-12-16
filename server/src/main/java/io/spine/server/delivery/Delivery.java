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
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import com.google.protobuf.Duration;
import com.google.protobuf.util.Durations;
import io.spine.annotation.Experimental;
import io.spine.annotation.Internal;
import io.spine.annotation.VisibleForTesting;
import io.spine.base.Mistake;
import io.spine.core.BoundedContextName;
import io.spine.core.BoundedContextNames;
import io.spine.logging.WithLogging;
import io.spine.server.ContextSpec;
import io.spine.server.NodeId;
import io.spine.server.bus.MulticastDispatchListener;
import io.spine.server.delivery.memory.InMemoryShardedWorkRegistry;
import io.spine.server.storage.StorageFactory;
import io.spine.string.Stringifiers;
import io.spine.type.TypeName;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.collect.ImmutableSet.toImmutableSet;
import static io.spine.server.delivery.InboxMessageStatus.DELIVERED;
import static java.lang.String.format;
import static java.util.Collections.synchronizedList;

/**
 * Delivers the messages to the entities.
 *
 * <p>Splits the incoming messages into shards and allows one to deliver the
 * messages to their destinations on a per-shard basis. One and only one application server node
 * serves the messages from the given shard at a time, which prevents any concurrent modifications
 * of entity state. If an application runs on several nodes, this holds only if they share
 * the {@linkplain ShardedWorkRegistry work registry}.
 *
 * <p>Delegates the message dispatching and low-level handling of message duplicates to
 * {@linkplain #newInbox(TypeName, BoundedContextName) inboxes} of each target entity.
 * The respective inboxes should be created in each of {@code Entity} repositories.
 *
 * <h2>Configuration</h2>
 *
 * <h3>Delivery Strategy</h3>
 *
 * <p>By default, a shard is assigned according to the identifier of the target entity. The
 * messages heading to a single entity will always reside in a single shard. However,
 * the framework users may {@linkplain DeliveryBuilder#setStrategy(DeliveryStrategy) customize}
 * this behavior.
 *
 * <p>The typical customization would be to specify the same shard index for the related targets.
 * E.g. if there is an {@code OrderAggregate}, {@code OrderItemAggregate}
 * and {@code OrderItemProjection}, they could share the same shard index. In this way the messages
 * headed to these entities will be dispatched and processed together. In turn, that will reduce
 * the eventual consistency lag between {@code C} side (i.e. aggregate state updates)
 * and {@code Q} side (i.e. the respective updates in projections).
 *
 * <h3>Deduplication</h3>
 *
 * <p>As long as the underlying storage and transport mechanisms are restricted by the CAP theorem,
 * there may be duplicates in the messages written, read or dispatched. The {@code Delivery}
 * responds to it by storing some of the already delivered messages for longer and using them as
 * a source for deduplication.
 *
 * <p>{@linkplain DeliveryBuilder#setDeduplicationWindow(Duration) Provides} the time-based
 * deduplication capabilities to eliminate the messages, which may have been already delivered
 * to their targets. The duplicates will be detected among the messages, which are not older than
 * {@code now - [deduplication window]}.
 *
 * <h3>Customizing {@code InboxStorage}</h3>
 *
 * <p>{@code Delivery} is responsible for providing the {@link InboxStorage} for every inbox
 * registered. Framework users may {@linkplain DeliveryBuilder#setInboxStorage(InboxStorage)
 * configure} the storage. By default, the {@code InboxStorage} for the delivery is created
 * by the {@linkplain DeliveryBuilder#setStorageFactory(StorageFactory) storage factory}
 * and is single-tenant. In case there is at least one multi-tenant {@code BoundedContext}
 * served by the {@code Delivery}, the {@code InboxStorage} should be configured
 * to support the multi-tenancy.
 *
 * <h3>Catch-up</h3>
 *
 * <p>In addition to delivering the messages sent in real-time, {@code Delivery} dispatches
 * the historical events sent to the catching-up projections. These events are dispatched through
 * the same shards as the live messages. A special {@link CatchUpStation} is responsible for
 * handling this use-case. See more on that in the respective section.
 *
 * <p>To control how many historical events are read and put into shards, the end-users may
 * configure the {@linkplain DeliveryBuilder#setCatchUpPageSize(int) maximum number of messages}
 * read from the history at a time. This is helpful to balance the per-shard throughput, so
 * that the live messages are still dispatched through the same shards in a reasonable time.
 *
 * <p>The statuses of the catch-up processes are stored in a dedicated
 * {@link CatchUpStorage}. The {@code DeliveryBuilder} {@linkplain
 * DeliveryBuilder#setCatchUpStorage(CatchUpStorage) exposes an API} for the customization of this
 * storage. The catch-up processes of all Bounded Contexts and all tenants share it,
 * so it must be single-tenant, as it is by default.
 *
 * <p>If an application runs on several nodes, they must share this storage too. Otherwise,
 * a node that does not know of a catch-up started on another node would deliver live events
 * to the projections under the catch-up.
 *
 * <h3>Observers</h3>
 *
 * <p>Once a message is written to the {@code Inbox},
 * the {@linkplain Delivery#subscribe(ShardObserver) pre-configured shard observers} are
 * {@linkplain ShardObserver#onMessage(InboxMessage) notified}. In this way any third-party
 * environment planners, load balancers, and schedulers may plug into the delivery and perform
 * various routines to enable the further processing of the sharded messages. In a distributed
 * environment a message queue may be used to notify the node cluster of a shard that has some
 * messages pending for the delivery.
 *
 * <h3>Work registry</h3>
 *
 * <p>Once an application node picks the shard to deliver the messages from it, it registers itself
 * in a {@link ShardedWorkRegistry}. It serves as a list of locks-per-shard that only allows one
 * to pick a shard to a single node at a time. The registry is required to build
 * a {@code Delivery} and is set by calling
 * {@link DeliveryBuilder#setWorkRegistry(ShardedWorkRegistry)}.
 *
 * <p>If an application runs on several nodes, they must share the registry. Otherwise, two nodes
 * may deliver the messages of one shard at the same time. A message may then be handled twice,
 * and a change of an entity may be lost.
 *
 * <h3>Dispatching messages</h3>
 *
 * <h4>Delivery stages</h4>
 *
 * <p>The delivery process for each shard index is split into {@link DeliveryStage}s. In scope of
 * each stage, a certain number of messages is read from the respective shard of the {@code Inbox}.
 * The messages are grouped per-target and delivered in batches if possible. The maximum
 * number of the messages within a {@code DeliveryStage} can be
 * {@linkplain DeliveryBuilder#setPageSize(int) configured}.
 *
 * <p>After each {@code DeliveryStage} it is possible to stop the delivery by
 * {@link DeliveryBuilder#setMonitor(DeliveryMonitor) supplying} a custom delivery monitor.
 * Please refer to the {@link DeliveryMonitor documentation} for the details.
 *
 * <h4>Conveyor and stations</h4>
 *
 * <p>In a scope of {@code DeliveryStage} the page of the {@code InboxMessage}s is placed
 * to the {@link Conveyor} responsible for tracking the status of each message.
 * The conveyor is run through the pipeline of stations, each modifying the state of the messages.
 * At the end of the pipeline, the changes made to the messages are committed to the underlying
 * {@code InboxStorage} in a bulk. Such an approach allows one to minimize the number of the
 * requests sent to the storage.
 *
 * <p>As long as the new {@code DeliveryStage} is started, the new instance of the {@code Conveyor}
 * is created.
 *
 * <p>Below is the list of the conveyor stations in the pipeline.
 *
 * <p><b>1. Catch-up station</b>
 *
 * <p>This station is responsible for dispatching the historical events in
 * {@link InboxMessageStatus#TO_CATCH_UP TO_CATCH_UP} status to the respective targets. Also,
 * while the target entity is under a catch-up, all the live messages headed to it are ignored.
 * Once the catch-up is completed, this station handles the transition period, in which the last
 * batch of the historical events and live messages are dispatched together, even if they take
 * several pages of the shard. See {@link CatchUpStation} for more details.
 *
 * <p><b>2. Live delivery station</b>
 *
 * <p>This station is responsible for dispatching the messages sent in real-time. It ignores
 * the messages in {@link InboxMessageStatus#TO_CATCH_UP TO_CATCH_UP} status. Another responsibility
 * of this station is to set for how long the delivered messages should be kept according to the
 * {@linkplain DeliveryBuilder#setDeduplicationWindow(Duration) deduplication window} settings.
 * See {@link LiveDeliveryStation} for more details.
 *
 * <p><b>3. Cleanup station</b>
 *
 * <p>This station removes the messages that are already delivered and are no longer needed for the
 * deduplication. See {@link CleanupStation} for the description.
 *
 * <p><b>Deduplication</b>
 *
 * <p>During the dispatching, {@code Conveyor} keeps track of the delivered messages. The stations
 * performing the actual message dispatching rely on this knowledge and deduplicate
 * the messages prior to calling the target's endpoint.
 *
 * <p>Additionally, the {@code Delivery} provides a {@linkplain DeliveredMessagesCache cache of recently
 * delivered messages}. Each instance of the {@code Conveyor} has access to it and uses it
 * in deduplication procedures.
 *
 * <h3>Local environment</h3>
 *
 * <p>By default, the delivery is configured to
 * {@linkplain Delivery#local(NodeId, StorageFactory) run locally}. It
 * uses a {@linkplain LocalDispatchingObserver see-and-dispatch observer}, which delivers the
 * messages from the observed shard once a message is passed to its
 * {@link LocalDispatchingObserver#onMessage(InboxMessage) onMessage(InboxMessage)} method. This
 * process is synchronous.
 *
 * <p>To deal with the multi-threaded access in local mode,
 * an {@linkplain InMemoryShardedWorkRegistry} is used. It operates on top of the
 * {@code synchronized} in-memory data structures and prevents several threads from picking up the
 * same shard. Other nodes do not see this registry, so the local mode suits only an application
 * that runs on a single node.
 *
 * <h3>Shard maintenance</h3>
 *
 * <p>A catch-up needs to know that the {@code Delivery} has processed a shard. It asks for it
 * with a special message, which the {@code Delivery} delivers through the shard to the System
 * context of the Bounded Context that serves the projections.
 */
@SuppressWarnings("ClassWithTooManyMethods" /* It's fine for a centerpiece. */)
public final class Delivery implements WithLogging {

    /**
     * The width of the deduplication window in a local environment.
     *
     * <p>Selected to be pretty big to avoid dispatching duplicates to any entities.
     */
    private static final Duration LOCAL_DEDUPLICATION_WINDOW = Durations.fromSeconds(30);

    /**
     * The name of the system bounded context that performs the delivery of signals.
     *
     * <p>This name is used to initialize the storage implementations.
     */
    private static final BoundedContextName SYSTEM_DELIVERY =
            BoundedContextNames.newName("__System_Delivery__");

    /**
     * The strategy of assigning a shard index for a message that is delivered to a particular
     * target.
     */
    private final DeliveryStrategy strategy;

    /**
     * For how long we keep the previously delivered message per-target to ensure the new messages
     * aren't duplicates.
     */
    private final Duration deduplicationWindow;

    /**
     * The deliveries of the registered inboxes, which dispatch the postponed messages.
     *
     * <p>Once messages arrive for the postponed processing, a corresponding delivery is selected
     * by the state type of the target {@code Entity} and the Bounded Context of the message.
     */
    private final InboxDeliveries deliveries;

    /**
     * The observers that are notified when a message is written into a particular shard.
     */
    private final List<ShardObserver> shardObservers;

    /**
     * The registry keeping track of which shards are processed by which application nodes.
     */
    private final ShardedWorkRegistry workRegistry;

    /**
     * The storage of messages to deliver.
     */
    private final InboxStorage inboxStorage;

    /**
     * The storage of ongoing catch-up process states.
     */
    private final CatchUpStorage catchUpStorage;

    /**
     * How many messages to read per query when recalling the historical events from the event log
     * during the catch-up.
     */
    private final int catchUpPageSize;

    /**
     * The monitor of delivery stages.
     */
    private final DeliveryMonitor monitor;

    /**
     * The cache of the locally delivered messages.
     */
    private final DeliveredMessagesCache deliveredMessagesCache;

    /**
     * The maximum amount of messages to deliver within a {@link DeliveryStage}.
     */
    private final int pageSize;

    /**
     * The ID of the node on which this {@code Delivery} runs.
     */
    private final NodeId nodeId;

    /**
     * The listener of the dispatching operations inside the {@link io.spine.server.bus.MulticastBus
     * MulticastBus}es.
     *
     * <p>Responsible for sending the notifications to the shard observers.
     */
    private final DeliveryDispatchListener dispatchListener =
            new DeliveryDispatchListener(this::onNewMessage);

    Delivery(DeliveryBuilder builder) {
        this.strategy = builder.getStrategy();
        this.workRegistry = builder.getWorkRegistry();
        this.deduplicationWindow = builder.getDeduplicationWindow();
        this.inboxStorage = builder.getInboxStorage();
        this.catchUpStorage = builder.getCatchUpStorage();
        this.catchUpPageSize = builder.getCatchUpPageSize();
        this.monitor = builder.getDeliveryMonitor();
        this.pageSize = builder.getPageSize();
        this.nodeId = builder.nodeId();
        this.deliveries = new InboxDeliveries();
        this.shardObservers = synchronizedList(new ArrayList<>());
        this.deliveredMessagesCache = new DeliveredMessagesCache();
    }

    /**
     * Creates an instance of new {@code Builder} of {@code Delivery}.
     *
     * @param nodeId
     *         the identifier of the server node on which the built {@code Delivery} runs
     */
    public static DeliveryBuilder newBuilder(NodeId nodeId) {
        return new DeliveryBuilder(nodeId);
    }

    /**
     * Creates a new instance of {@code Delivery} suitable for a local and development environment.
     *
     * <p>In this setup, the {@code InboxMessage}s are delivered to their targets synchronously.
     *
     * <p>Uses a {@linkplain UniformAcrossAllShards#singleShard() single-shard} splitting.
     *
     * <p>The sessions of the shards are kept in the memory of this node, so the created
     * {@code Delivery} suits only an application that runs on a single node.
     *
     * @param nodeId
     *         the identifier of the server node on which the created {@code Delivery} runs
     * @param storageFactory
     *         the factory of the storages of the created {@code Delivery}
     * @see #localAsync(NodeId, StorageFactory) to create an asynchronous version of
     *         the local {@code Delivery}
     */
    public static Delivery local(NodeId nodeId, StorageFactory storageFactory) {
        return localWithShardsAndWindow(nodeId, storageFactory, 1, LOCAL_DEDUPLICATION_WINDOW);
    }

    /**
     * Creates a new instance of {@code Delivery} for a local and development environment.
     *
     * <p>The {@code InboxMessage}s are delivered to their targets asynchronously.
     *
     * <p>The returned instance of {@code Delivery} is configured to use
     * {@linkplain UniformAcrossAllShards#singleShard() the single shard}.
     *
     * <p>The sessions of the shards are kept in the memory of this node, so the created
     * {@code Delivery} suits only an application that runs on a single node.
     *
     * @param nodeId
     *         the identifier of the server node on which the created {@code Delivery} runs
     * @param storageFactory
     *         the factory of the storages of the created {@code Delivery}
     * @see #local(NodeId, StorageFactory) to create a synchronous version of
     *         the local {@code Delivery}
     */
    public static Delivery localAsync(NodeId nodeId, StorageFactory storageFactory) {
        var delivery = newBuilder(nodeId)
                .setStorageFactory(storageFactory)
                .setWorkRegistry(new InMemoryShardedWorkRegistry())
                .setStrategy(UniformAcrossAllShards.singleShard())
                .build();
        delivery.subscribe(new LocalDispatchingObserver(delivery, true));
        return delivery;
    }

    /**
     * Creates a new instance of {@code Delivery} suitable for a local and development environment
     * with the given number of shards.
     */
    @VisibleForTesting
    static Delivery localWithShardsAndWindow(NodeId nodeId,
                                             StorageFactory storageFactory,
                                             int shardCount,
                                             Duration deduplicationWindow) {
        checkArgument(shardCount > 0, "Shard count must be positive");
        checkNotNull(deduplicationWindow);

        var strategy = UniformAcrossAllShards.forNumber(shardCount);
        return localWithStrategyAndWindow(nodeId, storageFactory, strategy, deduplicationWindow);
    }

    @VisibleForTesting
    static Delivery localWithStrategyAndWindow(NodeId nodeId,
                                               StorageFactory storageFactory,
                                               DeliveryStrategy strategy,
                                               Duration deduplicationWindow) {
        var delivery = newBuilder(nodeId)
                .setStorageFactory(storageFactory)
                .setWorkRegistry(new InMemoryShardedWorkRegistry())
                .setDeduplicationWindow(deduplicationWindow)
                .setStrategy(strategy)
                .build();
        delivery.subscribe(new LocalDispatchingObserver(delivery));
        return delivery;
    }

    /**
     * Creates a new instance of {@code Delivery} that makes all signals skip
     * the {@code Inbox}es and be delivered straight to their respective targets.
     *
     * <p>In this mode, no signals are stored in the {@code InboxStorage}. Also, the signals
     * are not sharded.
     *
     * <p>This mode only suits the applications that operate in a single-thread mode
     * and in scope of a single JVM. Typically, that would be some tools executing
     * linear-style jobs, which aim for the maximum performance under
     * strictly controlled circumstances.
     *
     * <p>Any concurrent dispatching of signals (command posting, receiving external events, etc.)
     * will likely break the consistency of their target entities.
     *
     * <p>This API is experimental. Use with caution.
     *
     * @param nodeId
     *         the identifier of the server node on which the created {@code Delivery} runs
     * @param storageFactory
     *         the factory of the storages of the created {@code Delivery}
     * @return a new instance of {@code Delivery}
     */
    @Experimental
    public static Delivery direct(NodeId nodeId, StorageFactory storageFactory) {
        var delivery = newBuilder(nodeId)
                .setStorageFactory(storageFactory)
                .setWorkRegistry(new InMemoryShardedWorkRegistry())
                .setStrategy(UniformAcrossAllShards.singleShard())
                .setInboxStorage(NoOpInboxStorage.instance())
                .build();
        delivery.subscribe(update -> {
            var action = delivery.deliveries.get(update);
            action.deliverDirectly(update);
        });
        return delivery;
    }

    /**
     * Delivers the messages put into the shard with the passed index to their targets.
     *
     * <p>At a given moment of time, exactly one application node may serve messages from
     * a particular shard. Therefore, in scope of this delivery, an approach based on pessimistic
     * locking per-{@code ShardIndex} is applied.
     *
     * <p>In case the given shard is already processed by some node, this method does nothing and
     * returns {@code Optional.empty()}.
     *
     * <p>The content of the shard is read and delivered on a page-by-page basis. The runtime
     * exceptions occurring while a page is being delivered are accumulated and then the first
     * exception is rethrown, if any.
     *
     * <p>After all the pages are read, the delivery process is launched again for the same shard.
     * It is required in order to handle the messages that may have been put to the same shard
     * as an outcome of the first-wave messages. The process is also launched again if
     * the statuses of the catch-up jobs change while the pages are being delivered, so that
     * the messages held under the previous status are delivered before the later ones.
     *
     * <p>Once the shard has no more messages to deliver, the delivery process ends, releasing
     * the lock for the respective {@code ShardIndex}.
     *
     * @param index
     *         the shard index to deliver the messages from.
     * @return the statistics on the performed delivery, or {@code Optional.empty()} if there
     *         was no delivery performed
     */
    @CanIgnoreReturnValue
    public Optional<DeliveryStats> deliverMessagesFrom(ShardIndex index) {
        PickUpOutcome outcome;
        try {
            outcome = workRegistry.pickUp(index, nodeId);
        } catch (RuntimeException e) {
            return onRuntimeFailure(index, e);
        }
        if (outcome.hasAlreadyPicked()) {
            return onAlreadyPickedUp(index, outcome.getAlreadyPicked());
        }
        var session = outcome.getSession();
        monitor.onDeliveryStarted(index);

        RunResult runResult;
        var totalDelivered = 0;
        try {
            do {
                runResult = runDelivery(session);
                totalDelivered += runResult.deliveredCount();
            } while (runResult.shouldRunAgain());
        } finally {
            workRegistry.release(session);
        }
        var stats = new DeliveryStats(index, totalDelivered);
        monitor.onDeliveryCompleted(stats);
        var lateMessage = inboxStorage.newestMessageToDeliver(index);
        lateMessage.ifPresent(this::onNewMessage);

        return Optional.of(stats);
    }

    /**
     * Notifies the {@code DeliveryMonitor} telling about the runtime error
     * occurred while performing the delivery from a certain shard.
     *
     * <p>Executes the failure handler {@code Action} returned by the monitor.
     *
     * <p>If the monitor tells to repeat the delivery, returns the stats of the repeated
     * delivery process, if any.
     */
    private Optional<DeliveryStats> onRuntimeFailure(ShardIndex shard, RuntimeException e) {
        var failure = new RuntimeFailure(shard, e, () -> deliverMessagesFrom(shard));
        var result = monitor.onShardPickUpFailure(failure)
                            .execute();
        return result;
    }

    /**
     * Notifies the {@code DeliveryMonitor} telling the shard, from which the delivery
     * was asked to run, is already picked up.
     *
     * <p>Executes the failure handler {@code Action} returned by the monitor.
     *
     * <p>If the monitor tells to repeat the delivery, returns the stats of the repeated
     * delivery process, if any.
     */
    private Optional<DeliveryStats> onAlreadyPickedUp(ShardIndex shard, ShardAlreadyPickedUp pickedUp) {
        var failure = new AlreadyPickedUp(shard, pickedUp, () -> deliverMessagesFrom(shard));
        var result = monitor.onShardAlreadyPicked(failure)
                            .execute();
        return result;
    }

    /**
     * Runs the delivery for the shard, whose session is passed.
     *
     * <p>The messages are read page-by-page according to the {@link #pageSize page size} setting.
     *
     * <p>After delivering each page of messages, a {@code DeliveryStage} is produced.
     * The configured {@link #monitor DeliveryMonitor} may stop the execution according to
     * the monitored {@code DeliveryStage}.
     *
     * <p>Each page is delivered according to the catch-up jobs read anew after the page is
     * read. A catch-up process stores the status of its job before it sends the messages that
     * an older status would mishandle. Read after the page, the jobs reflect each status stored
     * before the messages of the page were written. A page that holds only delivered messages,
     * kept for the deduplication, has nothing to deliver. It goes through the stations with
     * no jobs, which saves a read.
     *
     * <p>The messages held under a status of a job, such as those paused while the job is
     * {@linkplain CatchUpStatus#FINALIZING finalizing}, stay in the pages already read. If
     * the statuses changed in the middle of a run, the later pages would overtake them.
     * Therefore, once the jobs or their statuses differ from those of the first read of
     * the run, the run ends without delivering the page, and the next run reads the shard
     * from its start. Until then, the jobs of the first read stand for all the later ones,
     * so they are indexed once per run.
     *
     * <p>A page that has a message held for a {@linkplain CatchUpStatus#COMPLETED completed}
     * catch-up is delivered together with the other messages held for completed catch-ups
     * in the shard. See {@link #withHeldForCompleted withHeldForCompleted(..)} for the details.
     *
     * @return the results of the run
     */
    private RunResult runDelivery(ShardSessionRecord session) {
        var index = session.getIndex();

        var startingPage = inboxStorage.readAll(index, pageSize);
        var maybePage = Optional.of(startingPage);

        var shouldContinue = true;
        List<DeliveryStage> stages = new ArrayList<>();
        var baseline = new CatchUpBaseline();
        while (shouldContinue && maybePage.isPresent()) {
            var currentPage = maybePage.get();
            var messages = currentPage.contents();
            if (!messages.isEmpty()) {
                var jobs = catchUpJobsFor(messages, baseline);
                if (baseline.changed()) {
                    break;
                }
                var toDeliver = withHeldForCompleted(messages, index, jobs, baseline);
                if (baseline.changed()) {
                    break;
                }
                var stage = deliverMessages(toDeliver, index, jobs);
                stages.add(stage);
                shouldContinue = monitorTellsToContinueAfter(stage);
            }
            if (shouldContinue) {
                maybePage = currentPage.next();
            }
        }

        int totalMessagesDelivered = stages.stream()
                                           .map(DeliveryStage::getMessagesDelivered)
                                           .reduce(0, Integer::sum);
        return new RunResult(totalMessagesDelivered, !shouldContinue, baseline.changed());
    }

    /**
     * Reads the catch-up jobs and compares them with the passed baseline, unless all
     * the passed messages of a page are delivered.
     *
     * @return the jobs of the baseline, or no jobs if all the messages are delivered
     */
    private CatchUpJobs catchUpJobsFor(ImmutableList<InboxMessage> messages,
                                       CatchUpBaseline baseline) {
        var hasUndelivered = messages.stream()
                                     .anyMatch(message -> message.getStatus() != DELIVERED);
        return hasUndelivered
               ? baseline.compare(catchUpStorage.readJobs())
               : CatchUpJobs.none();
    }

    /**
     * Adds to the messages of a page the other messages held for completed catch-ups
     * in the shard, if the page has any of them.
     *
     * <p>Once a catch-up is completed, its held messages are delivered at once. The second
     * copy of each event is dropped, and the events are sorted by time. These messages may take
     * more than one page, so all of them are delivered with the first page that has one.
     * They are all in the shard by then. A message is held only by a run that sees its
     * catch-up finalizing, and the first run that sees the catch-up completed starts from
     * the beginning of the shard.
     *
     * <p>The held messages are read after the jobs. A new catch-up of the same instances may
     * start in between, and its messages are held too. So the jobs are read again, and
     * the passed baseline tells whether they changed.
     *
     * @param page
     *         the messages of the page
     * @param index
     *         the shard of the page
     * @param jobs
     *         the catch-up jobs read for the page
     * @param baseline
     *         the jobs of the run to compare the jobs read again with
     * @return the messages of the page, followed by the other messages held for
     *         the completed catch-ups
     */
    private ImmutableList<InboxMessage> withHeldForCompleted(ImmutableList<InboxMessage> page,
                                                             ShardIndex index,
                                                             CatchUpJobs jobs,
                                                             CatchUpBaseline baseline) {
        var holdsAny = page.stream()
                           .anyMatch(jobs::heldForCompleted);
        if (!holdsAny) {
            return page;
        }
        var inPage = page.stream()
                         .map(InboxMessage::getId)
                         .collect(toImmutableSet());
        var result = ImmutableList.<InboxMessage>builder()
                                  .addAll(page);
        var held = inboxStorage.readToCatchUp(index);
        while (held.hasNext()) {
            var message = held.next();
            if (!inPage.contains(message.getId()) && jobs.heldForCompleted(message)) {
                result.add(message);
            }
        }
        baseline.compare(catchUpStorage.readJobs());
        return result.build();
    }

    private DeliveryStage deliverMessages(ImmutableList<InboxMessage> messages,
                                          ShardIndex index,
                                          CatchUpJobs catchUpJobs) {
        var conveyor = new Conveyor(messages, deliveredMessagesCache);
        DeliveryAction action = new GroupByTargetAndDeliver(deliveries, monitor, conveyor);
        List<Station> stations = conveyorStationsFor(catchUpJobs, action);
        var stage = launch(conveyor, stations, index);
        return stage;
    }

    /**
     * Launches the conveyor, running it through the passed stations and processing the messages
     * in the specified shard.
     *
     * <p>Once all the stations complete their routine, this {@code DeliveryStage} is considered
     * completed.
     *
     * @return the delivery stage results
     */
    private DeliveryStage launch(Conveyor conveyor, Iterable<Station> stations, ShardIndex index) {
        var deliveredInBatch = 0;

        for (var station : stations) {
            var result = station.process(conveyor);
            result.errors()
                  .throwIfAny();
            deliveredInBatch += result.deliveredCount();
        }
        notifyOfDuplicatesIn(conveyor);
        conveyor.flushTo(inboxStorage);

        return newStage(index, deliveredInBatch);
    }

    private ImmutableList<Station> conveyorStationsFor(CatchUpJobs catchUpJobs,
                                                       DeliveryAction action) {
        return ImmutableList.of(
                new MaintenanceStation(deliveryInfoWith(catchUpJobs)),
                new CatchUpStation(action, catchUpJobs),
                new LiveDeliveryStation(action, deduplicationWindow),
                new CleanupStation()
        );
    }

    private static DeliveryRunInfo deliveryInfoWith(CatchUpJobs catchUpJobs) {
        return DeliveryRunInfo.newBuilder()
                              .addAllCatchUpJob(catchUpJobs.all())
                              .build();
    }

    private void notifyOfDuplicatesIn(Conveyor conveyor) {
        var streamOfDuplicates = conveyor.recentDuplicates();
        streamOfDuplicates.forEach((message) -> {
            var delivery = deliveries.get(message);
            delivery.onDuplicate(message);
        });
    }

    private static DeliveryStage newStage(ShardIndex index, int deliveredInBatch) {
        return DeliveryStage
                .newBuilder()
                .setIndex(index)
                .setMessagesDelivered(deliveredInBatch)
                .build();
    }

    private boolean monitorTellsToContinueAfter(DeliveryStage stage) {
        return monitor.shouldContinueAfter(stage);
    }

    /**
     * Notifies that the contents of the shard with the given index have been updated
     * with some message.
     *
     * <p>An exception thrown by an observer is logged, unless it is a {@link Mistake},
     * which is rethrown.
     *
     * @param message
     *         a message that was written into the shard
     */
    @SuppressWarnings("OverlyBroadCatchBlock")
    private void onNewMessage(InboxMessage message) {
        for (var observer : shardObservers) {
            try {
                observer.onMessage(message);
            } catch (Mistake m) {
                throw m;
            } catch (Exception e) {
                logger().atError().withCause(e).log(() -> format(
                        "Error calling a shard observer with the message `%s`.",
                        Stringifiers.toString(message)));
            }
        }
    }

    /**
     * Creates an instance of {@link Inbox.Builder} for the given entity type
     * in the given Bounded Context.
     *
     * <p>The built inbox is registered in this {@code Delivery}.
     *
     * <p>A message sent through the built inbox is delivered to the inbox of the same
     * entity type in the same context. When several contexts have entities of one type,
     * as the System contexts do, each context receives only its own messages.
     *
     * @param entityStateType
     *         the name of the state type of the entities, to which the inbox will belong
     * @param context
     *         the name of the Bounded Context, to which the entity belongs
     * @param <I>
     *         the type of entity identifiers
     * @return the builder for the {@code Inbox}
     */
    public <I> Inbox.Builder<I> newInbox(TypeName entityStateType, BoundedContextName context) {
        return Inbox.newBuilder(entityStateType, context, this, inboxWriter());
    }

    /**
     * Returns a listener of the dispatching operations occurring in the
     * {@link io.spine.server.bus.MulticastBus MulticastBus}es.
     */
    @Internal
    public MulticastDispatchListener dispatchListener() {
        return dispatchListener;
    }

    /**
     * Subscribes to the updates of shard contents.
     *
     * <p>The passed observer will be notified that the contents of a shard with a particular index
     * were changed.
     *
     * @param observer
     *         an observer to notify of updates.
     */
    public void subscribe(ShardObserver observer) {
        shardObservers.add(observer);
    }

    /**
     * Registers the passed {@code Inbox} and puts its {@linkplain Inbox#delivery() delivery
     * callbacks} into the list of those to be called, when the previously sharded messages
     * are dispatched to their targets.
     */
    void register(Inbox<?> inbox) {
        deliveries.register(inbox);
    }

    /**
     * Determines the shard index for the message, judging by the identifier of the entity,
     * to which this message is dispatched.
     *
     * @param entityId
     *         the ID of the entity, to which the message is heading
     * @param entityStateType
     *         the name of the state type of the entity, to which the message is heading
     * @return the index of the shard for the message
     */
    ShardIndex whichShardFor(Object entityId, TypeName entityStateType) {
        return strategy.determineIndex(entityId, entityStateType);
    }

    /**
     * Unregisters the given {@code Inbox} and removes all the {@linkplain Inbox#delivery()
     * delivery callbacks} previously registered by this {@code Inbox}.
     */
    void unregister(Inbox<?> inbox) {
        deliveries.unregister(inbox);
    }

    /**
     * Returns the instance of {@link InboxStorage} used by this {@code Delivery}.
     */
    @VisibleForTesting
    InboxStorage inboxStorage() {
        return inboxStorage;
    }

    /**
     * Returns the instance of {@link CatchUpStorage} used by this {@code Delivery}.
     */
    CatchUpStorage catchUpStorage() {
        return catchUpStorage;
    }

    /**
     * Returns the maximum number of events a catch-up reads from the event history at a time.
     */
    int catchUpPageSize() {
        return catchUpPageSize;
    }

    int shardCount() {
        return strategy.shardCount();
    }

    @VisibleForTesting
    ImmutableList<ShardObserver> shardObservers() {
        return ImmutableList.copyOf(shardObservers);
    }

    private InboxWriter inboxWriter() {
        return new NotifyingWriter(inboxStorage) {

            @Override
            protected void onShardUpdated(InboxMessage message) {
                Delivery.this.dispatchListener.notifyOf(message);
            }
        };
    }

    /**
     * Returns the specification of a Bounded Context describing the {@code Delivery} flow.
     *
     * <p>Usually, this context is single-tenant, as the batch processing
     * of {@code InboxMessage}s is more effective when the batches are not
     * split across tenants.
     *
     * @param multiTenant
     *         whether the Bounded Context supports multi-tenancy
     */
    @SuppressWarnings("WeakerAccess" /* Used in descendant libraries to configure storage. */)
    public static ContextSpec contextSpec(boolean multiTenant) {
        var name = SYSTEM_DELIVERY.value();
        return multiTenant ?
               ContextSpec.multiTenant(name) :
               ContextSpec.singleTenant(name);
    }
}
