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

import com.google.errorprone.annotations.CanIgnoreReturnValue;
import com.google.protobuf.Duration;
import io.spine.server.NodeId;
import io.spine.server.storage.StorageFactory;
import org.checkerframework.checker.nullness.qual.MonotonicNonNull;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.base.Preconditions.checkState;

/**
 * A builder for {@code Delivery} instances.
 */
@SuppressWarnings("ClassWithTooManyMethods")    // That's expected for the centerpiece configurator.
public final class DeliveryBuilder {

    /**
     * The default number of messages to be delivered in scope of a single {@link DeliveryStage}.
     */
    private static final int DEFAULT_PAGE_SIZE = 500;

    /**
     * The default number of the events to recall per single read operation during the catch-up.
     */
    private static final int DEFAULT_CATCH_UP_PAGE_SIZE = 500;

    /** The identifier of the server node on which the built {@code Delivery} runs. */
    private final NodeId nodeId;

    /** The factory of the storages that are not set. */
    private @MonotonicNonNull StorageFactory storageFactory;

    private @MonotonicNonNull InboxStorage inboxStorage;
    private @MonotonicNonNull CatchUpStorage catchUpStorage;
    private @MonotonicNonNull DeliveryStrategy strategy;
    private @MonotonicNonNull ShardedWorkRegistry workRegistry;
    private @MonotonicNonNull Duration deduplicationWindow;
    private @MonotonicNonNull DeliveryMonitor deliveryMonitor;
    private @MonotonicNonNull Integer pageSize;
    private @MonotonicNonNull Integer catchUpPageSize;

    /**
     * Creates a builder of a {@code Delivery} that runs on the given server node.
     *
     * <p>Prevents a direct instantiation of this class.
     *
     * @param nodeId
     *         the identifier of the server node on which the built {@code Delivery} runs
     */
    DeliveryBuilder(NodeId nodeId) {
        this.nodeId = checkNotNull(nodeId);
    }

    /**
     * Returns the identifier of the server node on which the built {@code Delivery} runs.
     */
    NodeId nodeId() {
        return nodeId;
    }

    /**
     * Checks whether the {@code StorageFactory} has been configured.
     *
     * @return {@code true} if the storage factory was set, {@code false} otherwise
     */
    public boolean hasStorageFactory() {
        return storageFactory != null;
    }

    /**
     * Returns the configured {@code StorageFactory}.
     *
     * @return the storage factory
     * @throws NullPointerException if the storage factory was not set
     */
    public StorageFactory getStorageFactory() {
        return checkNotNull(storageFactory);
    }

    /**
     * Checks whether the {@code InboxStorage} has been configured.
     *
     * @return {@code true} if the inbox storage was set, {@code false} otherwise
     */
    public boolean hasInboxStorage() {
        return inboxStorage != null;
    }

    /**
     * Returns the configured {@code InboxStorage}.
     *
     * @return the inbox storage
     * @throws NullPointerException if the inbox storage was not set
     */
    public InboxStorage getInboxStorage() {
        return checkNotNull(inboxStorage);
    }

    /**
     * Checks whether the {@code CatchUpStorage} has been configured.
     *
     * @return {@code true} if the catch-up storage was set, {@code false} otherwise
     */
    public boolean hasCatchUpStorage() {
        return catchUpStorage != null;
    }

    /**
     * Returns the configured {@code CatchUpStorage}.
     *
     * @return the catch-up storage
     * @throws NullPointerException if the catch-up storage was not set
     */
    public CatchUpStorage getCatchUpStorage() {
        return checkNotNull(catchUpStorage);
    }

    /**
     * Checks whether the {@code DeliveryStrategy} has been configured.
     *
     * @return {@code true} if the strategy was set, {@code false} otherwise
     */
    public boolean hasStrategy() {
        return strategy != null;
    }

    /**
     * Returns the configured {@code DeliveryStrategy}.
     *
     * @return the delivery strategy
     * @throws NullPointerException if the strategy was not set
     */
    public DeliveryStrategy getStrategy() {
        return checkNotNull(strategy);
    }

    /**
     * Checks whether the {@code ShardedWorkRegistry} has been configured.
     *
     * @return {@code true} if the work registry was set, {@code false} otherwise
     */
    public boolean hasWorkRegistry() {
        return workRegistry != null;
    }

    /**
     * Returns the configured {@code ShardedWorkRegistry}.
     *
     * @return the work registry
     * @throws NullPointerException if the work registry was not set
     */
    public ShardedWorkRegistry getWorkRegistry() {
        return checkNotNull(workRegistry);
    }

    /**
     * Checks whether the deduplication window has been configured.
     *
     * @return {@code true} if the deduplication window was set, {@code false} otherwise
     */
    public boolean hasDeduplicationWindow() {
        return deduplicationWindow != null;
    }

    /**
     * Returns the configured deduplication window.
     *
     * @return the deduplication window
     * @throws NullPointerException if the deduplication window was not set
     */
    public Duration getDeduplicationWindow() {
        return checkNotNull(deduplicationWindow);
    }

    /**
     * Checks whether the {@code DeliveryMonitor} has been configured.
     *
     * @return {@code true} if the delivery monitor was set, {@code false} otherwise
     */
    public boolean hasDeliveryMonitor() {
        return deliveryMonitor != null;
    }

    /**
     * Returns the configured {@code DeliveryMonitor}.
     *
     * @return the delivery monitor
     * @throws NullPointerException if the delivery monitor was not set
     */
    public DeliveryMonitor getDeliveryMonitor() {
        return checkNotNull(deliveryMonitor);
    }

    /**
     * Checks whether the page size has been configured.
     *
     * @return {@code true} if the page size was set, {@code false} otherwise
     */
    public boolean hasPageSize() {
        return pageSize != null;
    }

    /**
     * Returns the configured page size.
     *
     * @return the page size
     * @throws NullPointerException if the page size was not set
     */
    public Integer getPageSize() {
        return checkNotNull(pageSize);
    }

    /**
     * Checks whether the catch-up page size has been configured.
     *
     * @return {@code true} if the catch-up page size was set, {@code false} otherwise
     */
    public boolean hasCatchUpPageSize() {
        return catchUpPageSize != null;
    }

    /**
     * Returns the configured catch-up page size.
     *
     * @return the catch-up page size
     * @throws NullPointerException if the catch-up page size was not set
     */
    public Integer getCatchUpPageSize() {
        return checkNotNull(catchUpPageSize);
    }

    /**
     * Sets the registry in which the {@code Delivery} picks up a shard before delivering
     * the messages from it.
     *
     * <p>The registry is required.
     *
     * <p>If the application runs on several nodes, they must share the registry. Otherwise,
     * two nodes may deliver the messages of one shard at the same time.
     * An {@link io.spine.server.delivery.memory.InMemoryShardedWorkRegistry
     * InMemoryShardedWorkRegistry} suits only an application that runs on a single node.
     */
    @CanIgnoreReturnValue
    public DeliveryBuilder setWorkRegistry(ShardedWorkRegistry workRegistry) {
        this.workRegistry = checkNotNull(workRegistry);
        return this;
    }

    /**
     * Sets strategy of assigning a shard index for a message that is delivered to a particular
     * target.
     *
     * <p>If none set, {@link UniformAcrossAllShards#singleShard()} is used.
     */
    @CanIgnoreReturnValue
    public DeliveryBuilder setStrategy(DeliveryStrategy strategy) {
        this.strategy = checkNotNull(strategy);
        return this;
    }

    /**
     * Sets for how long the previously delivered messages should be kept in the {@code Inbox}
     * to ensure the incoming messages aren't duplicates.
     *
     * <p>If none set, zero duration is used.
     */
    @CanIgnoreReturnValue
    public DeliveryBuilder setDeduplicationWindow(Duration deduplicationWindow) {
        this.deduplicationWindow = checkNotNull(deduplicationWindow);
        return this;
    }

    /**
     * Sets the factory that creates the {@code InboxStorage} and the {@code CatchUpStorage},
     * if they are not set.
     *
     * <p>The factory is required unless both storages are set.
     *
     * <p>If the application runs on several nodes, the factory must create the storages that all
     * the nodes share. In-memory storages are suitable only for tests and local development.
     */
    @CanIgnoreReturnValue
    public DeliveryBuilder setStorageFactory(StorageFactory storageFactory) {
        this.storageFactory = checkNotNull(storageFactory);
        return this;
    }

    /**
     * Sets the custom {@code InboxStorage}.
     *
     * <p>If none set, the storage is created by the {@linkplain #setStorageFactory(StorageFactory)
     * storage factory}.
     */
    @CanIgnoreReturnValue
    public DeliveryBuilder setInboxStorage(InboxStorage inboxStorage) {
        this.inboxStorage = checkNotNull(inboxStorage);
        return this;
    }

    /**
     * Sets the custom {@code CatchUpStorage}.
     *
     * <p>The storage must be single-tenant, as the catch-ups of all tenants share it.
     *
     * <p>If none set, the storage is created by the {@linkplain #setStorageFactory(StorageFactory)
     * storage factory}.
     *
     * @throws IllegalArgumentException
     *         if the passed storage is multi-tenant
     */
    @CanIgnoreReturnValue
    public DeliveryBuilder setCatchUpStorage(CatchUpStorage catchUpStorage) {
        checkNotNull(catchUpStorage);
        checkArgument(!catchUpStorage.isMultiTenant(),
                      "The `CatchUpStorage` of a `Delivery` must be single-tenant.");
        this.catchUpStorage = catchUpStorage;
        return this;
    }

    /**
     * Sets the custom {@code DeliveryMonitor}.
     *
     * <p>If none set, {@link DeliveryMonitor#alwaysContinue()}  is used.
     */
    @CanIgnoreReturnValue
    public DeliveryBuilder setMonitor(DeliveryMonitor monitor) {
        this.deliveryMonitor = checkNotNull(monitor);
        return this;
    }

    /**
     * Sets the maximum amount of messages to deliver within a {@link DeliveryStage}.
     *
     * <p>If none set, {@linkplain #DEFAULT_PAGE_SIZE} is used.
     */
    @CanIgnoreReturnValue
    public DeliveryBuilder setPageSize(int pageSize) {
        checkArgument(pageSize > 0);
        this.pageSize = pageSize;
        return this;
    }

    /**
     * Sets the maximum number of events to read from an event store per single read operation
     * during the catch-up.
     *
     * <p>If none set, {@linkplain #DEFAULT_CATCH_UP_PAGE_SIZE} is used.
     */
    @CanIgnoreReturnValue
    public DeliveryBuilder setCatchUpPageSize(int catchUpPageSize) {
        checkArgument(catchUpPageSize > 0);
        this.catchUpPageSize = catchUpPageSize;
        return this;
    }

    /**
     * Creates a new {@code Delivery} with the configured properties.
     *
     * @throws IllegalStateException
     *         if the {@code ShardedWorkRegistry} is not set;
     *         or if the {@code InboxStorage} or the {@code CatchUpStorage} is not set,
     *         and there is no {@code StorageFactory} to create it
     */
    public Delivery build() {
        // Goes first, so that a failure leaves no created storages behind.
        checkState(workRegistry != null,
                   "Cannot build a `Delivery` without the `ShardedWorkRegistry`." +
                           " Please call `setWorkRegistry()`.");

        if (strategy == null) {
            strategy = UniformAcrossAllShards.singleShard();
        }

        if (deduplicationWindow == null) {
            deduplicationWindow = Duration.getDefaultInstance();
        }

        if (this.inboxStorage == null) {
            this.inboxStorage = factoryOf("InboxStorage").createInboxStorage(false);
        }

        if (this.catchUpStorage == null) {
            this.catchUpStorage = factoryOf("CatchUpStorage").createCatchUpStorage(false);
        }

        if (deliveryMonitor == null) {
            deliveryMonitor = DeliveryMonitor.alwaysContinue();
        }

        if (pageSize == null) {
            pageSize = DEFAULT_PAGE_SIZE;
        }

        if (catchUpPageSize == null) {
            catchUpPageSize = DEFAULT_CATCH_UP_PAGE_SIZE;
        }

        var delivery = new Delivery(this);
        return delivery;
    }

    /**
     * Obtains the factory to create the storage that is not set.
     *
     * @param storageName
     *         the simple name of the storage class, as it appears in the name of its setter
     * @throws IllegalStateException
     *         if the factory is not set
     */
    private StorageFactory factoryOf(String storageName) {
        checkState(storageFactory != null,
                   "Cannot build a `Delivery` without the `%s`." +
                           " Please call `setStorageFactory()` or `set%s()`.",
                   storageName, storageName);
        return storageFactory;
    }
}
