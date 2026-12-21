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
import com.google.common.collect.ImmutableSet;
import com.google.errorprone.annotations.CanIgnoreReturnValue;
import com.google.protobuf.Any;
import com.google.protobuf.Timestamp;
import com.google.protobuf.util.Timestamps;
import io.spine.annotation.Internal;
import io.spine.base.EntityState;
import io.spine.base.EventMessage;
import io.spine.base.Identifier;
import io.spine.core.Event;
import io.spine.core.EventContext;
import io.spine.core.Versions;
import io.spine.grpc.MemoizingObserver;
import io.spine.server.BoundedContext;
import io.spine.server.delivery.event.AllShardsFinalized;
import io.spine.server.delivery.event.CatchUpCompleted;
import io.spine.server.delivery.event.CatchUpRequested;
import io.spine.server.delivery.event.CatchUpStarted;
import io.spine.server.delivery.event.EntityPreparedForCatchUp;
import io.spine.server.delivery.event.FinalizationStarted;
import io.spine.server.delivery.event.HistoryEventsRecalled;
import io.spine.server.delivery.event.HistoryFullyRecalled;
import io.spine.server.delivery.event.LiveEventsPickedUp;
import io.spine.server.delivery.event.ShardProcessed;
import io.spine.server.delivery.event.ShardProcessingRequested;
import io.spine.server.event.EventFactory;
import io.spine.server.event.EventStreamQuery;
import io.spine.server.event.EventStreamQuery.Limit;
import io.spine.server.event.NoReaction;
import io.spine.server.event.React;
import io.spine.server.procman.ProcessManager;
import io.spine.server.projection.ProjectionRepository;
import io.spine.server.tuple.EitherOf2;
import io.spine.server.tuple.EitherOf3;
import io.spine.type.TypeName;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.IntStream;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;
import static com.google.protobuf.util.Durations.fromMillis;
import static io.spine.core.TypeUrlFields.typeNameIn;
import static io.spine.server.delivery.CatchUpMessages.allShardsFinalized;
import static io.spine.server.delivery.CatchUpMessages.catchUpCompleted;
import static io.spine.server.delivery.CatchUpMessages.finalizationStarted;
import static io.spine.server.delivery.CatchUpMessages.fullyRecalled;
import static io.spine.server.delivery.CatchUpMessages.limitOf;
import static io.spine.server.delivery.CatchUpMessages.liveEventsPickedUp;
import static io.spine.server.delivery.CatchUpMessages.recalled;
import static io.spine.server.delivery.CatchUpMessages.shardProcessingRequested;
import static io.spine.server.delivery.CatchUpMessages.started;
import static io.spine.server.delivery.CatchUpMessages.toFilters;
import static io.spine.server.delivery.CatchUpStatus.COMPLETED;
import static io.spine.server.delivery.CatchUpStatus.CUS_UNDEFINED;
import static io.spine.server.delivery.CatchUpStatus.FINALIZING;
import static io.spine.server.delivery.CatchUpStatus.IN_PROGRESS;
import static io.spine.server.delivery.CatchUpStatus.STARTED;
import static io.spine.server.delivery.DeliveryStrategy.newIndex;
import static io.spine.server.route.EventRoute.noTargets;
import static java.util.stream.Collectors.toList;
import static java.util.stream.Collectors.toSet;

/**
 * A process that performs a projection catch-up.
 *
 * <p>Every System context has a repository of these processes. A catch-up starts when
 * a projection repository asks the System context of its own context for it. The process then
 * posts its events on the bus of the System context. The dispatchers of the domain context are
 * registered on that bus too, so they get the events of the process as well.
 *
 * <p>The process finds the projection repository, and the event store to read the history from,
 * in the open Bounded Context that serves the projection type of the job.
 *
 * <p>While recalling the event history, the process relies on the work of {@code Delivery},
 * which follows the status of the process and delivers messages in {@code TO_CATCH_UP} status
 * instead of live {@code TO_DELIVER} messages to the catching-up targets.
 *
 * <p>The tricky part is so called "turbulence" period, i.e. the time when the catch-up comes
 * close to the current time in the event history. In this phase the task is to understand when to
 * stop reading the history and switch back to delivering the live events dispatched to the
 * catching-up projections. To do so, a special {@code FINALIZING} status is introduced. Observed
 * by {@code Delivery} it tells to perform a transition from dispatching {@code TO_CATCH_UP} events
 * back to delivering those {@code TO_DELIVER}. See more on that below.
 *
 * <p>In this version of the process implementation, the turbulence period always equals 500 ms
 * meaning that the catch-up starts its finalization when the event history is read
 * up until {@code now - 500 ms}.
 *
 * <p>In its lifecycle, the process moves through several statuses, and only forward.
 * A signal that would move the process back, such as one delivered again after a failure,
 * is ignored.
 *
 * <p>A process manager stores its state after its handler is done, so a handler cannot rely
 * on the {@code Delivery} seeing the new status before the handler ends. Where the order
 * matters, the process changes its status in one handler, emits an event for itself, and does
 * the rest of the work when it gets that event back. By then, the new status is stored.
 *
 * <h3>{@linkplain CatchUpStatus#CUS_UNDEFINED Not started}</h3>
 *
 * <p>The process is created in this status upon receiving the {@code CatchUpRequested} event.
 * The further actions include:
 *
 * <ol>
 *     <li>The status of the catch-up process is set to {@link CatchUpStatus#STARTED STARTED},
 *     and the process emits the start signal for itself.
 *
 *     <li>When the process gets the start signal back, it sends the signal to the target
 *     projection repository, which kills the state of the matching entities. For a catch-up
 *     of all the instances, these are all the stored ones, archived and deleted included.
 * </ol>
 *
 * <h3>{@linkplain CatchUpStatus#STARTED STARTED}</h3>
 *
 * <p>In this status, the process waits until each projection instance that received
 * the start signal has deleted its state and reported that it is ready. Then the process
 * moves to {@link CatchUpStatus#IN_PROGRESS IN_PROGRESS} and performs the first read
 * from the event history.
 *
 * <p>If no instance receives the start signal, there is nothing to wait for. This happens
 * when a catch-up of all the instances finds none of them stored, for example, when it
 * builds a newly introduced projection type from the event history. The process then reads
 * the history at once. As it cannot tell which shards the instances to be built belong to,
 * it treats every shard as affected by the catch-up. See the {@code FINALIZING} status below.
 *
 * <h3>{@link CatchUpStatus#IN_PROGRESS IN_PROGRESS}</h3>
 *
 * <p>When the process is in this status, the event history is read and the matching events are sent
 * to the {@code Inbox}es of the corresponding projections.
 *
 * <p>The catch-up maintains this status until the history is read till the point in time,
 * which is very close to the {@link io.spine.base.Time#currentTime() Time.currentTime()}.
 * When this time comes, the events arriving to the {@code EventStore} are very likely
 * to be just-emitted in a live mode. Therefore, the process needs to decide whether
 * the history is fully read, or to continue the traversal through the history.
 *
 * <p>At this stage the actions are as follows.
 *
 * <ol>
 *      <li>The historical event messages are read from
 *      the {@link io.spine.server.event.EventStore EventStore} respecting
 *      the time range requested and the time of the last read operation performed by this process.
 *      The maximum number of the events read is determined by
 *      {@linkplain DeliveryBuilder#setCatchUpPageSize(int) one of the Delivery settings}.
 *
 *      <li>Depending on the targets requested for the catch-up, the events are posted to the
 *      corresponding entities.
 *
 *      <li>Unless the timestamps of the events are getting close to the current time, a
 *      {@link HistoryEventsRecalled} is emitted, leaving the process in the {@code IN_PROGRESS}
 *      status and triggering the next round similar to this one.
 *
 *      <p>If the timestamps of the events read on this step are as close to the current time as
 *      the turbulence period, the {@link HistoryFullyRecalled} is emitted.
 * </ol>
 *
 * <h3>{@link CatchUpStatus#FINALIZING FINALIZING}</h3>
 *
 * <p>The process moves to this status when the event history has been fully recalled and the
 * corresponding {@code HistoryFullyRecalled} is received. It then signals itself that
 * the finalization has started, and reads the rest of the history only when it gets that
 * signal back. So by the time of the read, the {@code Delivery} sees the process
 * {@code FINALIZING}. At this stage, the {@code Delivery} stops the propagation of the events
 * to the catch-up messages, waiting for this process to populate the inboxes with the messages
 * arriving to be dispatched during the turbulence period. Potentially, the inboxes will contain
 * the duplicates produced by both the live users and this process. To deal with it, the
 * {@code Delivery} deduplicates them. See {@link CatchUpStation} for more details.
 *
 * <p>The historical data pushed by the catch-up is dispatched through a number of shards,
 * each processed by the {@code Delivery} independently of each other. Each time {@code Delivery}
 * reads a batch of messages to deliver from a shard, it reads the details of the catch-up
 * processes. By interpreting the status of each catch-up, {@code Delivery} decides on the actions
 * to apply to the historical events. For instance, once a catch-up is {@code COMPLETED}, the events
 * still held for it are delivered: the last historical events and the live events paused while
 * the catch-up was finalizing. The events held in a shard are delivered at once, even if they
 * take several batches: the copies are dropped, and the events are sorted chronologically
 * before the delivery. If a delivery run sees a catch-up change its status, it ends, and
 * the next run starts from the beginning of the shard, so these events are delivered before
 * the messages that follow them in the shard.
 *
 * <p>Before moving to the catch-up completion, it is required to make sure every historical event
 * has been seen and dispatched by the {@code Delivery}. So if the catch-up process is moved
 * to the {@code COMPLETED} state too early, some historical events may reach the projections
 * after the live events that followed them.
 *
 * <p>It's important to understand that different shards may be processed at different speeds and
 * potentially by different application nodes. Therefore, in order to switch to the
 * {@code COMPLETED} status, a catch-up process must ensure that <b>each</b> shard was processed
 * by the {@code Delivery} that witnessed the catch-up process in its {@code FINALIZING} state.
 * Such evidence would mean that the {@code Delivery} has reached the point in time by which
 * three things already happened:
 *
 * <ol type="a">
 *     <li>the catch-up process has emitted all the events from the history,
 *
 *     <li>the catch-up process has signaled itself after sending the last historical events,
 *
 *     <li>all these events were dispatched already — otherwise, the process wasn't going
 *     to be in its {@code FINALIZING} state.
 * </ol>
 *
 * <p>In order to guarantee that prior to moving to the {@code COMPLETED} status, the catch-up
 * process emits special {@link ShardProcessingRequested} events for each shard. The events are
 * dispatched to a {@link ShardMaintenanceProcess}, which responds back by emitting
 * {@link ShardProcessed} events. The {@code Delivery} knows about these special-case signals
 * and appends the data in these events with its own picture of ongoing catch-up
 * processes and their statuses. By receiving {@code ShardProcessed} events populated with this
 * information the catch-up process knows which status was seen by the {@code Delivery}
 * at the moment when it had been dispatching the events from a certain shard.
 *
 * <p>The actions at this stage are as follows.
 *
 * <ol>
 *      <li>All the remaining messages of the matching event types are read from
 *      the {@link io.spine.server.event.EventStore EventStore}.
 *      In this operation the read limits set by the {@code Delivery} are NOT used, since
 *      the goal is to read the remainder of the events.
 *
 *      <li>The {@link LiveEventsPickedUp} event is emitted. This allows some time for the posted
 *      events to become visible to the {@code Delivery}.
 *
 *      <li>In the next round of delivery, the emitted {@link LiveEventsPickedUp} event is
 *      dispatched back to this process. By this time, the last batch of the historical events
 *      has already been sent to their destinations. However, not all of them may have been yet
 *      delivered due to their large number or to the I/O performance. To ensure that every
 *      historical event was seen by the {@code Delivery}, a special
 *      {@link ShardProcessingRequested} event is emitted for every shard involved into
 *      dispatching the historical events up until now.
 *
 *      <li>Each {@link ShardProcessingRequested} event triggers the {@code Delivery} to read
 *      and dispatch the signals from a specific shard. Being sent, these events are dispatched
 *      to a special system {@link ShardMaintenanceProcess} serving as a handler. By reacting
 *      to a {@code ShardProcessingRequested}, the latter maintenance process emits
 *      a {@link ShardProcessed} event, telling that the {@code Delivery} has worked its way
 *      through the messages present in this shard.
 *
 *      <li>The catch-up process handles each {@code ShardProcessed} event. By gathering the data
 *      from these events, the catch-up is able to tell when all the affected shards were
 *      fully processed by the {@code Delivery}. Once all shards are processed, the process
 *      moves to the {@code COMPLETED} status and signals itself. When it gets that signal back,
 *      it emits {@link CatchUpCompleted}. So by the time the completion is reported,
 *      the {@code COMPLETED} status is stored, and a catch-up of the same instances may start.
 * </ol>
 *
 * <h3>{@link CatchUpStatus#COMPLETED COMPLETED}</h3>
 *
 * <p>Once the {@code CatchUpCompleted} event is received, some live events and some historical
 * events that were located in the "turbulence" window are still paused for dispatching.
 * To ensure they are processed in each shard, the catch-up emits a number of
 * {@code ShardProcessingRequested} events again. By dispatching them, it makes sure that
 * the {@code Delivery} observes the change of catch-up status to {@code COMPLETED} and moves onto
 * de-duplicating and delivering the previously "paused" events.
 *
 * <p>After that, a normal delivery flow is resumed. The catch-up process stops its execution.
 */
@Internal
@SuppressWarnings("ClassWithTooManyMethods")    // It does a lot.
public final class CatchUpProcess extends ProcessManager<CatchUpId, CatchUp, CatchUp.Builder> {

    /**
     * The name of the type of the process state.
     *
     * <p>Used for the message routing.
     */
    static final TypeName TYPE = TypeName.from(CatchUp.getDescriptor());

    /**
     * The duration of the turbulence period, counting back from the current time.
     */
    private static final Turbulence TURBULENCE = Turbulence.of(fromMillis(500));

    /**
     * The delivery of the messages to the projections to catch up.
     *
     * <p>Set by the {@linkplain CatchUpRepository repository} when it configures the process.
     */
    private @MonotonicNonNull Delivery delivery;

    /**
     * The Bounded Context that serves the projections to catch up.
     *
     * <p>Set by the {@linkplain CatchUpRepository repository} when it configures the process.
     */
    private @MonotonicNonNull BoundedContext domainContext;

    /**
     * Creates a new instance of the process with the given ID.
     */
    CatchUpProcess(CatchUpId id) {
        super(id);
    }

    /**
     * Assigns the delivery of the messages to the projections to catch up.
     */
    void injectDelivery(Delivery delivery) {
        this.delivery = checkNotNull(delivery);
    }

    /**
     * Assigns the Bounded Context that serves the projections to catch up.
     *
     * <p>The process lives in the System context of this context.
     *
     * @throws IllegalArgumentException
     *         if the passed context is a System context, which serves no projections
     *         of its own to catch up
     */
    // A domain context is its own domain context, the very same instance.
    @SuppressWarnings({"ObjectEquality", "ReferenceEquality"})
    void injectDomainContext(BoundedContext context) {
        checkNotNull(context);
        var domain = context.internalAccess()
                            .domainContext();
        checkArgument(domain == context,
                      "The catch-up process `%s` needs a domain context," +
                              " but `%s` is the System context of `%s`.",
                      id(), context, domain);
        this.domainContext = context;
    }

    private Delivery delivery() {
        checkState(delivery != null,
                   "The catch-up process `%s` is not configured with a `Delivery`.", id());
        return delivery;
    }

    /**
     * Moves the process from {@code Not Started} to {@code STARTED} state and emits
     * the {@link CatchUpStarted} event, which this process handles next.
     *
     * <p>The time of the last read stays unset. So the first read starts at the time specified
     * in the request and includes the events with exactly this time: people are used to saying
     * "I want to catch up since 1 PM" meaning "counting the events that happened at 1 PM sharp".
     * See {@link #readStart()}.
     *
     * <p>The process copies the projection type from its ID into its state, where the type
     * is a column. So the storage of the jobs can find the jobs of a projection type.
     *
     * <p>If the projections belong to a multi-tenant Bounded Context, the process remembers
     * the tenant of the request. It then processes only the messages of this tenant.
     *
     * <p>A request that comes once the process is past {@code STARTED}, such as one delivered
     * again after a failure, is ignored. Handling it would reset the instances and start
     * the process over. While the process is {@code STARTED}, a request is handled again.
     * So a failure before the start signals are sent leaves the start to be completed.
     */
    @React
    EitherOf2<CatchUpStarted, NoReaction> handle(CatchUpRequested e, EventContext ctx) {
        var status = builder().getStatus();
        if (status != CUS_UNDEFINED && status != STARTED) {
            return EitherOf2.withB(noReaction());
        }
        var request = e.getRequest();
        builder().setRequest(request)
                 .setStatus(STARTED)
                 .setProjectionType(projectionType().value());
        if (domainContext().isMultiTenant()) {
            builder().setTenant(ctx.actorContext()
                                   .getTenantId());
        }
        return EitherOf2.withA(started(e.getId()));
    }

    /**
     * Sends the start signal to the catching-up targets, or moves on to {@code IN_PROGRESS}
     * when there is no instance to wait for.
     *
     * <p>The process emits this event for itself once it is {@code STARTED}. So by the time
     * the start signals are delivered, the {@code Delivery} sees the process {@code STARTED}.
     *
     * <p>Several important things happen at this stage:
     * <ol>
     *      <li>The {@link CatchUpStarted} event is dispatched directly to the inboxes of the
     *      catching-up targets based on the original catch-up request. A request with no
     *      targets selects every stored instance, whatever its lifecycle flags.
     *
     *      <li>The identifiers of the catch-up targets are defined. They are set according to
     *      the actual IDs of the projections to which the {@code CatchUpStarted} has been
     *      dispatched. It is important to know the target IDs, since their state has to be
     *      deleted before the dispatching of the first historical event.
     *
     *      <li>The number of the projection instances to catch-up is remembered. The process
     *      then waits for {@link EntityPreparedForCatchUp} events to arrive for each of
     *      the instances before reading the events from the history.
     * </ol>
     *
     * <p>If the {@code CatchUpStarted} event reaches no instance, the process does not wait.
     * It treats every shard as affected by the catch-up, moves to {@code IN_PROGRESS}, and
     * performs the first read from the event history right away, emitting either
     * {@code HistoryEventsRecalled} or {@code HistoryFullyRecalled}. See the class-level
     * documentation for the reasons.
     *
     * <p>Otherwise, the handler emits nothing, as the results of its work are dispatched
     * directly to the inboxes of the catching-up projections.
     *
     * <p>Acts only while the process is {@code STARTED}.
     */
    @React
    EitherOf3<HistoryEventsRecalled, HistoryFullyRecalled, NoReaction>
    handle(CatchUpStarted e, EventContext ctx) {
        if (builder().getStatus() != STARTED) {
            return emitNoReaction();
        }
        dispatchCatchUpStarted(e, ctx);
        if (builder().getInstancesToClear() > 0) {
            return emitNoReaction();
        }
        recordAllShardsAsAffected();
        return startRecalling();
    }

    private void dispatchCatchUpStarted(CatchUpStarted started, EventContext ctx) {
        var event = wrapAsEvent(started, ctx);
        var targetIds = dispatchAll(ImmutableList.of(event));
        builder().setInstancesToClear(targetIds.size());
    }

    /**
     * Waits until all the projection instances report they are ready for the history events
     * to be dispatched.
     *
     * <p>Once all the instances are ready, performs the first reading from the event history
     * and dispatches the results to the inboxes of respective projections.
     *
     * <p>If the history has been read fully (i.e. until the start of the {@linkplain Turbulence
     * turbulence period}), emits a {@code HistoryFullyRecalled} event. Otherwise, emits
     * {@code HistoryEventsRecalled} by which it triggers the next round of history reading.
     *
     * <p>The reports are counted only while the process is {@code STARTED}, that is, until
     * the count reaches zero. A later report, such as one delivered again after a failure,
     * is ignored. Counting it would start another round of history reading, and some events
     * could reach the instances twice.
     */
    @React
    EitherOf3<HistoryEventsRecalled, HistoryFullyRecalled, NoReaction>
    handle(EntityPreparedForCatchUp event) {
        if (builder().getStatus() != STARTED) {
            return emitNoReaction();
        }
        var leftToClear = builder().getInstancesToClear() - 1;
        builder().setInstancesToClear(leftToClear);
        if (leftToClear > 0) {
            return emitNoReaction();
        }
        return startRecalling();
    }

    /**
     * Moves the process to {@code IN_PROGRESS} and performs the first read
     * from the event history.
     */
    private EitherOf3<HistoryEventsRecalled, HistoryFullyRecalled, NoReaction> startRecalling() {
        builder().setStatus(IN_PROGRESS);
        return recallMoreEvents();
    }

    /**
     * Performs the second and all the following reads from the event history and dispatches the
     * historical events to the inboxes of the catching-up projections.
     *
     * <p>If the history has been read fully (i.e. until the start of the {@linkplain Turbulence
     * turbulence period}), emits a {@code HistoryFullyRecalled} event. Otherwise,
     * emits {@code HistoryEventsRecalled} by which it triggers the next round of history reading.
     *
     * <p>Acts only while the process is {@code IN_PROGRESS}. A signal that comes in any other
     * status, such as one delivered again after the process has moved on, is ignored. Reading
     * the history in that case would dispatch the events that came after the catch-up, and
     * those could reach the instances twice.
     */
    @React
    EitherOf3<HistoryEventsRecalled, HistoryFullyRecalled, NoReaction>
    handle(HistoryEventsRecalled event) {
        if (builder().getStatus() != IN_PROGRESS) {
            return emitNoReaction();
        }
        return recallMoreEvents();
    }

    /**
     * Reads the event history starting from the last event read and dispatches the events to the
     * inboxes of the target projections.
     *
     * <p>Each read operation is bounded by the {@linkplain #readStart() start of the read}
     * and the start of the {@linkplain Turbulence turbulence period}.
     *
     * <p>Read operations are also supplied with a query limit configured for this process. Thus,
     * the events of the same microsecond may be split between query pages. A storage may keep
     * the time of events only to the microsecond, as Datastore does. Such a storage cannot tell
     * the events of one microsecond apart, so the next page, which starts after the last event
     * read, would skip the rest of its microsecond. To deal with this issue, this method strips
     * the events of the most recent microsecond from the query result and reads all of them
     * in the next read round. If all the events of a full page belong to one microsecond,
     * the method reads all the events of this microsecond at once, with no limit.
     *
     * <p>After reading, the time of the last dispatched event is recorded to the process state
     * and is used as a starting point for the next read round.
     *
     * <p>If there were no events read, the history is considered fully recalled. The process
     * will still have to deal with the event potentially emitted during the turbulence.
     *
     * <p>Never returns {@code NoReaction}; the return type only matches that of the handlers,
     * which pass this result on.
     */
    private EitherOf3<HistoryEventsRecalled, HistoryFullyRecalled, NoReaction> recallMoreEvents() {
        var id = builder().getId();
        var request = builder().getRequest();

        var readBefore = TURBULENCE.whenStarts();
        var limit = queryLimit();
        var readInThisRound = readMore(request, readBefore, limit);
        if (!readInThisRound.isEmpty()) {
            var stripped = stripLastMicrosecond(readInThisRound);
            if (stripped.size() == limit.getValue()) {
                stripped = readWholeMicrosecond(request, stripped, readBefore);
            }

            var lastEvent = stripped.get(stripped.size() - 1);
            var lastEventTimestamp = lastEvent.getContext().getTimestamp();
            builder().setWhenLastRead(lastEventTimestamp);
            dispatchAll(stripped);
        } else {
            return EitherOf3.withB(fullyRecalled(id));
        }
        return EitherOf3.withA(recalled(id));
    }

    /**
     * Sets the process status to {@link CatchUpStatus#FINALIZING FINALIZING} and emits
     * the {@link FinalizationStarted} event, which this process handles next.
     *
     * <p>A signal that comes in any status but {@code IN_PROGRESS} and {@code FINALIZING},
     * such as one delivered again once the process is {@code COMPLETED}, is ignored.
     * Finalizing the process once more would read the events that came after the catch-up,
     * and those could reach the instances twice.
     * While the process is {@code FINALIZING}, the finalization starts again, so a failure
     * that happens during the finalization leaves it to be completed.
     */
    @React
    EitherOf2<FinalizationStarted, NoReaction> handle(HistoryFullyRecalled event) {
        var status = builder().getStatus();
        if (status != IN_PROGRESS && status != FINALIZING) {
            return EitherOf2.withB(noReaction());
        }
        builder().setStatus(FINALIZING);
        return EitherOf2.withA(finalizationStarted(event.getId()));
    }

    /**
     * Reads all the remaining events, then dispatches those to the projection inboxes.
     *
     * <p>The process emits this event for itself once it is {@code FINALIZING}. So by the time
     * of the read, the {@code Delivery} holds back the live events of the targets. If
     * the status were stored after the read, a live event that arrived between the read and
     * the store would be dropped and never replayed.
     *
     * <p>Emits a {@code LiveEventsPickedUp} event, which is dispatched to this process
     * in the next round.
     *
     * <p>Acts only while the process is {@code FINALIZING}.
     */
    @React
    EitherOf2<LiveEventsPickedUp, NoReaction> handle(FinalizationStarted event) {
        if (builder().getStatus() != FINALIZING) {
            return EitherOf2.withB(noReaction());
        }
        return EitherOf2.withA(runFinalization(event.getId()));
    }

    private LiveEventsPickedUp runFinalization(CatchUpId id) {
        var request = builder().getRequest();
        var events = readMore(request, null, null);
        if (events.size() > 0) {
            var lastEventTimestamp = events.get(events.size() - 1).timestamp();
            builder().setWhenLastRead(lastEventTimestamp);
            dispatchAll(events);
        }
        return liveEventsPickedUp(id);
    }

    /**
     * Emits an additional {@link ShardProcessingRequested} event and thus triggers the processing
     * of the potentially omitted live events in each of the shards affected in this
     * catch-up process.
     *
     * <p>The {@code Delivery} is equipped with a {@link MaintenanceStation}. While any catch-up
     * is {@code FINALIZING}, the station stamps each {@code ShardProcessingRequested} event with
     * the catch-up jobs as the {@code Delivery} sees them. The stamp comes back to this process
     * in the {@link ShardProcessed} event.
     *
     * <p>The main goal of such a trick is to ensure that each of the affected shards was
     * processed by a {@code Delivery} that saw this catch-up {@code FINALIZING}, and so held
     * its historical events along with the live ones. Otherwise, moving to the {@code COMPLETED}
     * status right away could let some historical events reach the projections after the live
     * events that followed them.
     *
     * <p>See the {@link ShardMaintenanceProcess} that handles each of the emitted requests
     * for the shard processing.
     */
    @React
    List<ShardProcessingRequested> handle(LiveEventsPickedUp event) {
        var affectedShards = builder().getAffectedShardList();
        var totalShards = builder().getTotalShards();
        var messages = toShardEvents(totalShards, affectedShards);
        return messages;
    }

    /**
     * Waits until all of the shards are guaranteed to have all of their historical events
     * seen and dispatched by the {@code Delivery}.
     *
     * <p>By gathering the data from {@code ShardProcessed} events, the catch-up
     * process tracks the shards that are already ready for the catch-up completion. Once all
     * of the shards affected by this process become ready, the process moves to
     * the {@code COMPLETED} status and emits {@code AllShardsFinalized}, which it handles next.
     *
     * <p>If, for some reason, a {@code ShardProcessed} event is dispatched to this process when
     * its status is already {@code COMPLETED}, this reactor method does nothing.
     *
     * <p>See the class-level documentation for more details and the big picture.
     */
    @React
    EitherOf3<AllShardsFinalized, ShardProcessingRequested, NoReaction>
    handle(ShardProcessed event) {
        var builder = builder();
        if (builder.getStatus() == COMPLETED) {
            return emitNoReaction();
        }

        var id = builder.getId();
        var stateVisibleToDelivery = findJob(id, event.getRunInfo());
        if (stateVisibleToDelivery.isPresent()) {
            var observedJob = stateVisibleToDelivery.get();
            if (observedJob.getStatus() == FINALIZING) {
                var indexOfFinalized = event.getIndex().getIndex();
                if (!builder.getFinalizedShardList().contains(indexOfFinalized)) {
                    builder.addFinalizedShard(indexOfFinalized);
                }
                var affectedShards = builder.getAffectedShardList();
                if (builder.getFinalizedShardList().containsAll(affectedShards)) {
                    builder.setStatus(COMPLETED);
                    return EitherOf3.withA(allShardsFinalized(id));
                }
                return emitNoReaction();
            }
        }
        var stillRequested = shardProcessingRequested(id, event.getIndex());
        return EitherOf3.withB(stillRequested);
    }

    private static Optional<CatchUp> findJob(CatchUpId id, DeliveryRunInfo deliveryInfo) {
        var stateVisibileToDelivery = deliveryInfo.getCatchUpJobList()
                .stream()
                .filter((job) -> id.equals(job.getId()))
                .findFirst();
        return stateVisibileToDelivery;
    }

    /**
     * Emits {@link CatchUpCompleted}.
     *
     * <p>The process emits this event for itself once it is {@code COMPLETED}. So by the time
     * {@code CatchUpCompleted} is posted, a catch-up of the same instances may be started.
     *
     * <p>Acts only while the process is {@code COMPLETED}.
     */
    @React
    EitherOf2<CatchUpCompleted, NoReaction> handle(AllShardsFinalized event) {
        if (builder().getStatus() != COMPLETED) {
            return EitherOf2.withB(noReaction());
        }
        return EitherOf2.withA(catchUpCompleted(event.getId()));
    }

    /**
     * Upon the catch-up completion, requests an additional processing of the messages in those
     * shards, which were involved in the dispatching during the catch-up.
     *
     * <p>In this way, the process ensures that any events, whose delivery may have been potentially
     * paused during the process finalization, are propagated from their shards to the target
     * projection instances.
     */
    @React
    List<ShardProcessingRequested> on(CatchUpCompleted ignored) {
        var shardCount = builder().getTotalShards();
        var affectedShards = builder().getAffectedShardList();

        var events = toShardEvents(shardCount, affectedShards);
        return events;
    }

    /**
     * Returns the outcome of a handler that emits {@code NoReaction} in this case.
     *
     * @param <A>
     *         the type of the first event the handler may emit
     * @param <B>
     *         the type of the second event the handler may emit
     */
    private <A extends EventMessage, B extends EventMessage>
    EitherOf3<A, B, NoReaction> emitNoReaction() {
        return EitherOf3.withC(noReaction());
    }

    private Event wrapAsEvent(EventMessage event, EventContext context) {
        var factory = EventFactory.forImport(context.actorContext(), producerId());
        var result = factory.createEvent(event, Versions.zero());
        return result;
    }

    /**
     * Reads all the events of the microsecond to which the given full page belongs.
     *
     * <p>The events are read with no limit, from the start of the current read until
     * the end of the microsecond, or until the given time, whichever is earlier.
     * There are no events between the start of the read and this microsecond, since
     * the page holds the earliest of them.
     *
     * @param request
     *         the catch-up request
     * @param page
     *         a full page of the events, all of which belong to the same microsecond
     * @param readBefore
     *         the time before which the page was read
     */
    private List<Event> readWholeMicrosecond(CatchUp.Request request,
                                             List<Event> page,
                                             Timestamp readBefore) {
        var micros = Timestamps.toMicros(page.get(0).timestamp());
        var nextMicrosecond = Timestamps.fromMicros(micros + 1);
        var before = Timestamps.compare(nextMicrosecond, readBefore) < 0
                     ? nextMicrosecond
                     : readBefore;
        return readMore(request, before, null);
    }

    /**
     * Strips the events of the most recent microsecond from the given chronologically
     * sorted events.
     *
     * <p>If all the events belong to the same microsecond, returns them all.
     */
    private static List<Event> stripLastMicrosecond(List<Event> events) {
        var lastIndex = events.size() - 1;
        var lastMicros = Timestamps.toMicros(events.get(lastIndex).timestamp());
        for (var index = lastIndex; index >= 0; index--) {
            var micros = Timestamps.toMicros(events.get(index).timestamp());
            if (micros != lastMicros) {
                var result = events.subList(0, index + 1);
                return result;
            }
        }
        return events;
    }

    private List<ShardProcessingRequested> toShardEvents(int totalShards, List<Integer> indexes) {
        var id = builder().getId();
        return indexes
                .stream()
                .map(indexValue -> {
                    var shardIndex = newIndex(indexValue, totalShards);
                    var event = shardProcessingRequested(id, shardIndex);
                    return event;
                })
                .collect(toList());
    }

    private void recordAffectedShards(Set<Object> actualTargets) {
        var delivery = delivery();
        var projectionType = projectionType();

        var affectedShards =
                actualTargets.stream()
                             .map(t -> delivery.whichShardFor(t, projectionType))
                             .map(ShardIndex::getIndex)
                             .collect(toSet());
        var previouslyAffectedShards = builder().getAffectedShardList();
        Set<Integer> newValue = new TreeSet<>(affectedShards);
        newValue.addAll(previouslyAffectedShards);

        var totalShards = delivery.shardCount();
        builder().clearAffectedShard()
                 .addAllAffectedShard(newValue)
                 .setTotalShards(totalShards);
    }

    /**
     * Records every shard as affected by this catch-up.
     *
     * <p>Used when no instance receives the start signal, so the shards of the instances
     * to be built are unknown.
     *
     * <p>At the end of the catch-up, each affected shard is processed twice: before
     * the completion and after it. The latter run delivers the live events that
     * the {@code Delivery} held back in the shard while the catch-up was finalizing.
     */
    private void recordAllShardsAsAffected() {
        var totalShards = delivery().shardCount();
        var allShards = IntStream.range(0, totalShards)
                                 .boxed()
                                 .collect(toList());
        builder().clearAffectedShard()
                 .addAllAffectedShard(allShards)
                 .setTotalShards(totalShards);
    }

    @CanIgnoreReturnValue
    private Set<Object> dispatchAll(List<Event> events) {
        if (events.isEmpty()) {
            return ImmutableSet.of();
        }
        var repository = repository();
        var request = builder().getRequest();
        var packedIds = request.getTargetList();
        if (packedIds.isEmpty()) {
            return dispatchAll(repository, events, new HashSet<>());
        } else {
            var ids = unpack(repository, packedIds);
            return dispatchAll(repository, events, ids);
        }
    }

    /**
     * Dispatches the given list of events to the passed targets and returns the actual set of
     * entity identifiers to which the dispatching has been performed.
     *
     * @param repository
     *         the repository of the catching-up projections
     * @param events
     *         the events to dispatch
     * @param targets
     *         the set of identifiers of the targets to dispatch the events to;
     *         if empty, no particular targets are selected, so the target repository will
     *         decide on its own
     * @return the set of the identifiers to which the dispatching has been made in fact
     */
    @CanIgnoreReturnValue
    private Set<Object> dispatchAll(ProjectionRepository<Object, ?, ?> repository,
                                    List<Event> events,
                                    Set<Object> targets) {
        if (events.isEmpty()) {
            return noTargets();
        }
        Set<Object> actualTargets = new HashSet<>();
        var targetsForDispatch = targets.isEmpty()
                                 ? null
                                 : targets;
        for (var event : events) {
            var targetsOfThisDispatch = repository.sendToCatchingUp(event, targetsForDispatch);
            actualTargets.addAll(targetsOfThisDispatch);
        }
        if (!actualTargets.isEmpty()) {
            recordAffectedShards(actualTargets);
        }
        return actualTargets;
    }

    private List<Event> readMore(CatchUp.Request request,
                                 @Nullable Timestamp readBefore,
                                 @Nullable Limit limit) {
        if (readBefore != null
                && Timestamps.compare(readBefore, readStart()) <= 0) {
            return ImmutableList.of();
        }
        var query = toEventQuery(request, readBefore, limit);
        var observer = new MemoizingObserver<Event>();
        repository().eventStore()
                    .read(query, observer);
        var allEvents = observer.responses();
        return allEvents;
    }

    private static Set<Object> unpack(ProjectionRepository<Object, ?, ?> repository,
                                      List<Any> packedIds) {
        return packedIds.stream()
                        .map((any) -> Identifier.unpack(any, repository.idClass()))
                        .collect(toSet());
    }

    /**
     * Returns the maximum number of the events to read from the history at a time,
     * as configured for the {@code Delivery}.
     */
    private Limit queryLimit() {
        var pageSize = delivery().catchUpPageSize();
        return limitOf(pageSize);
    }

    /**
     * Returns the name of the state type of the projections to catch up.
     *
     * <p>If an earlier version of the framework created this process, its ID has
     * a type URL instead of the name.
     */
    private TypeName projectionType() {
        return typeNameIn(id().getProjectionType());
    }

    /**
     * Returns the Bounded Context that serves the projection type of this process.
     */
    private BoundedContext domainContext() {
        checkState(domainContext != null,
                   "The catch-up process `%s` is not configured with its Bounded Context.",
                   id());
        return domainContext;
    }

    /**
     * Returns the repository of the projections under this catch-up.
     *
     * <p>The repository is found in the Bounded Context that serves the projection type.
     */
    @SuppressWarnings("unchecked") // The repository serves the projection type of the job.
    private ProjectionRepository<Object, ?, ?> repository() {
        var stateClass = (Class<? extends EntityState<?>>) projectionType().toJavaClass();
        var repository = domainContext().internalAccess()
                                        .getRepository(stateClass);
        return (ProjectionRepository<Object, ?, ?>) repository;
    }

    /**
     * Returns the point in time from which the next read starts.
     *
     * <p>Until events are read, it is the time since which the catch-up is requested.
     * The next read then includes the events with exactly this time.
     *
     * <p>After that, it is the {@linkplain CatchUp#getWhenLastRead() time of the last event
     * read}. The next read then includes only the events with a later time.
     */
    private Timestamp readStart() {
        if (builder().hasWhenLastRead()) {
            return builder().getWhenLastRead();
        }
        return builder().getRequest()
                        .getSinceWhen();
    }

    private EventStreamQuery toEventQuery(CatchUp.Request request,
                                          @Nullable Timestamp readBefore,
                                          @Nullable Limit limit) {
        var filters = toFilters(request.getEventTypeList());
        var query = EventStreamQuery.newBuilder()
                .addAllFilter(filters);
        if (builder().hasWhenLastRead()) {
            query.setAfter(builder().getWhenLastRead());
        } else {
            query.setSince(request.getSinceWhen());
        }
        if (readBefore != null) {
            query.setBefore(readBefore);
        }
        if (limit != null) {
            query.setLimit(limit);
        }
        return query.build();
    }
}
