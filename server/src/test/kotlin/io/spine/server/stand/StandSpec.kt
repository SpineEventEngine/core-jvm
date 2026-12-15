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

package io.spine.server.stand

import com.google.protobuf.FieldMask
import io.kotest.assertions.throwables.shouldNotThrowAny
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.matchers.booleans.shouldBeTrue
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContain
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.optional.shouldBePresent
import io.kotest.matchers.shouldBe
import io.spine.client.ActorRequestFactory
import io.spine.client.EntityQueryToProto.transformWith
import io.spine.client.Query
import io.spine.client.Subscription
import io.spine.client.SubscriptionUpdate
import io.spine.client.Subscriptions
import io.spine.client.Target
import io.spine.client.Targets
import io.spine.client.Topic
import io.spine.grpc.StreamObservers.noOpObserver
import io.spine.protobuf.AnyPacker.pack
import io.spine.protobuf.AnyPacker.unpack
import io.spine.protobuf.isNotDefault
import io.spine.server.BoundedContext
import io.spine.server.BoundedContextBuilder.Companion.assumingTests
import io.spine.server.Given.CustomerAggregate
import io.spine.server.Given.CustomerAggregateRepository
import io.spine.server.entity.Repository
import io.spine.server.entity.given.Given.aggregateOfClass
import io.spine.server.entity.given.Given.projectionOfClass
import io.spine.server.projection.ProjectionRepository
import io.spine.server.stand.given.AloneWaiter
import io.spine.server.stand.given.Given.StandTestProjection
import io.spine.server.stand.given.Given.StandTestProjectionRepository
import io.spine.server.stand.given.StandTestEnv.AssertProjectQueryResults
import io.spine.server.stand.given.StandTestEnv.MemoizeQueryResponseObserver
import io.spine.server.stand.given.StandTestEnv.MemoizeSubscriptionCallback
import io.spine.server.stand.given.StandTestEnv.appendWithGeneratedProjects
import io.spine.server.stand.given.StandTestEnv.checkAndGetMessageList
import io.spine.server.stand.given.StandTestEnv.checkHasExactlyOne
import io.spine.server.stand.given.StandTestEnv.checkTypesEmpty
import io.spine.server.stand.given.StandTestEnv.createRequestFactory
import io.spine.server.stand.given.StandTestEnv.customerIdFor
import io.spine.server.stand.given.StandTestEnv.einCustomer
import io.spine.server.stand.given.StandTestEnv.einProject
import io.spine.server.stand.given.StandTestEnv.emptyUpdateCallback
import io.spine.server.stand.given.StandTestEnv.generateCustomers
import io.spine.server.stand.given.StandTestEnv.ids
import io.spine.server.stand.given.StandTestEnv.newContext
import io.spine.server.stand.given.StandTestEnv.projectIdFor
import io.spine.server.stand.given.StandTestEnv.resetTimestamp
import io.spine.server.stand.given.StandTestEnv.setupExpectedFindAllBehaviour
import io.spine.server.stand.given.StandTestEnv.storeSampleProject
import io.spine.server.stand.given.StandTestEnv.subscribeAndActivate
import io.spine.server.stand.given.StandTestEnv.verifyObserver
import io.spine.server.type.CommandEnvelope
import io.spine.test.commandservice.customer.Customer
import io.spine.test.commandservice.customer.command.CreateCustomer
import io.spine.test.commandservice.customer.event.CustomerCreated
import io.spine.test.integration.OrderId
import io.spine.test.integration.command.PlaceOrder
import io.spine.test.integration.event.OrderPlaced
import io.spine.test.projection.Project
import io.spine.test.projection.ProjectId
import io.spine.testing.server.tenant.TenantAwareTest
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

/**
 * Checks a single-tenant [Stand].
 *
 * [MultiTenantStandSpec] runs these cases again for a multi-tenant one.
 */
@DisplayName("`Stand` should")
internal open class StandSpec : TenantAwareTest() {

    /**
     * Tells if the `Stand` and the contexts that the cases create are multi-tenant.
     */
    protected var isMultiTenant: Boolean = false

    /**
     * Creates the queries and the topics of the cases.
     */
    protected var requestFactory: ActorRequestFactory = createRequestFactory(null)

    /**
     * The contexts built by the current test.
     *
     * They are closed after the test, so that the contexts of later tests can serve
     * the same types.
     */
    private val contexts = mutableListOf<BoundedContext>()

    @BeforeEach
    protected open fun setUp() {
        isMultiTenant = false
        requestFactory = createRequestFactory(null)
    }

    @AfterEach
    fun closeContexts() {
        contexts.forEach { it.closeIfOpen() }
        contexts.clear()
    }

    /**
     * Remembers the given context to close it after the test.
     *
     * @return the given context.
     */
    protected fun closeAfterTest(context: BoundedContext): BoundedContext {
        contexts.add(context)
        return context
    }

    @Nested inner class
    `register` {

        @Test
        fun `projection repositories`() {
            val context = closeAfterTest(assumingTests(isMultiTenant).build())
            val stand = context.stand()

            checkTypesEmpty(stand)

            stand.registerTypeSupplier(StandTestProjectionRepository())
            checkHasExactlyOne(stand.exposedTypes(), Project.getDescriptor())

            // As we registered a projection repo, known aggregate types should be still empty.
            stand.exposedAggregateTypes().shouldBeEmpty()

            stand.registerTypeSupplier(StandTestProjectionRepository())
            checkHasExactlyOne(stand.exposedTypes(), Project.getDescriptor())
        }

        @Test
        fun `aggregate repositories`() {
            val context = closeAfterTest(assumingTests(isMultiTenant).build())
            val stand = context.stand()

            checkTypesEmpty(stand)

            stand.registerTypeSupplier(CustomerAggregateRepository())

            val customerDescriptor = Customer.getDescriptor()
            checkHasExactlyOne(stand.exposedTypes(), customerDescriptor)
            checkHasExactlyOne(stand.exposedAggregateTypes(), customerDescriptor)

            stand.registerTypeSupplier(CustomerAggregateRepository())
            checkHasExactlyOne(stand.exposedTypes(), customerDescriptor)
            checkHasExactlyOne(stand.exposedAggregateTypes(), customerDescriptor)
        }
    }

    @Nested inner class
    `return empty list` {

        @Test
        fun `on read all when empty`() {
            val readAllCustomers = requestFactory.query().all(Customer::class.java)
            checkEmptyResultOnEmptyStorage(readAllCustomers)
        }

        @Test
        fun `on read by IDs when empty`() {
            val readCustomersById = requestFactory.query()
                .byIds(Customer::class.java, setOf(customerIdFor(1), customerIdFor(2)))
            checkEmptyResultOnEmptyStorage(readCustomersById)
        }

        private fun checkEmptyResultOnEmptyStorage(query: Query) {
            val stand = createStand()
            val responseObserver = MemoizeQueryResponseObserver()

            stand.execute(query, responseObserver)

            checkAndGetMessageList(responseObserver).shouldBeEmpty()
        }
    }

    @Nested inner class
    `return single result` {

        @Test
        fun `for projection read by ID`() {
            checkReadingProjectsById(1)
        }
    }

    @Nested inner class
    `return multiple results` {

        @Test
        fun `for projection batch read by IDs`() {
            checkReadingProjectsById(TOTAL_PROJECTS_FOR_BATCH_READING)
        }

        @Test
        fun `for projection batch read by IDs ignoring the field mask`() {
            val repository = StandTestProjectionRepository()
            val stand = createStand(repository)
            val querySize = 2
            val projectVersion = 1
            val ids = (0..<querySize).map { i ->
                projectIdFor(i).also {
                    storeSampleProject(repository, it, i.toString(), projectVersion)
                }
            }.toSet()
            val query = Project.query()
                .id().`in`(ids)
                .build(transformWith(requestFactory.query()))
            val idAndName = FieldMask.newBuilder()
                .addPaths("id")
                .addPaths("name")
                .build()
            val observer = AssertProjectQueryResults(ids, projectVersion)

            stand.execute(withFieldMask(query, idAndName), observer)

            verifyObserver(observer)
        }

        /**
         * Returns a copy of the given query with the deprecated field mask set in its format,
         * as a client that still relies on field masks would do.
         */
        @Suppress("DEPRECATION") // Setting the deprecated field to check it is ignored.
        private fun withFieldMask(query: Query, mask: FieldMask): Query {
            val format = query.format.toBuilder().setFieldMask(mask)
            return query.toBuilder()
                .setFormat(format)
                .build()
        }
    }

    @Nested inner class
    `trigger subscription callback` {

        @Test
        fun `upon update of aggregate`() {
            // Subscribe to changes of Customer aggregate.
            val repository = CustomerAggregateRepository()
            val stand = createStand(repository)
            val allCustomers = requestFactory.topic().allOf(Customer::class.java)
            val callback = MemoizeSubscriptionCallback()
            subscribeAndActivate(stand, allCustomers, callback)
            callback.newEntityState().shouldBeNull()

            // Post a new entity state.
            val customer = einCustomer()
            val customerId = customer.id
            val entity = aggregateOfClass(CustomerAggregate::class.java)
                .withId(customerId)
                .withState(customer)
                .withVersion(1)
                .build()
            stand.post(entity, repository.lifecycleOf(customerId))

            // Check the callback is called with the correct value.
            callback.newEntityState() shouldBe pack(customer)
        }

        @Test
        fun `upon update of projection`() {
            // Subscribe to changes of the `StandTestProjection`.
            val repository = StandTestProjectionRepository()
            val stand = createStand(repository)
            val allProjects = requestFactory.topic().allOf(Project::class.java)
            val callback = MemoizeSubscriptionCallback()
            subscribeAndActivate(stand, allProjects, callback)
            callback.newEntityState().shouldBeNull()

            // Post a new entity state.
            val project = einProject()
            val projectId = project.id
            val entity = projectionOfClass(StandTestProjection::class.java)
                .withId(projectId)
                .withState(project)
                .withVersion(1)
                .build()
            stand.post(entity, repository.lifecycleOf(projectId))

            // Check the callback is called with the correct value.
            callback.newEntityState() shouldBe pack(project)
        }

        @Test
        fun `upon receiving the event of observed type, when event is produced by Entity`() {
            // Subscribe to Customer aggregate updates.
            val repository = CustomerAggregateRepository()
            val stand = createStand(repository)
            val topic = requestFactory.topic().allOf(CustomerCreated::class.java)
            val callback = MemoizeSubscriptionCallback()
            subscribeAndActivate(stand, topic, callback)

            // Send a command creating a new Customer and triggering a CustomerCreated event.
            val customer = einCustomer()
            val customerId = customer.id
            val createCustomer = CreateCustomer.newBuilder()
                .setCustomerId(customerId)
                .setCustomer(customer)
                .build()
            val command = requestFactory.command().create(createCustomer)
            val cmd = CommandEnvelope.of(command)
            repository.dispatchCommand(cmd)

            // Check the callback is called with the correct event.
            val event = callback.newEvent().shouldNotBeNull()
            val origin = event.context().pastMessage.messageId()
            origin.asCommandId() shouldBe cmd.id()
            origin.typeName shouldBe cmd.command().enclosedTypeName().value()
            val eventMessage = unpack(event.message, CustomerCreated::class.java)
            eventMessage.customerId shouldBe customerId
            eventMessage.customer shouldBe customer
        }

        @Test
        fun `upon receiving the event of observed type produced by a standalone assignee`() {
            val waiter = AloneWaiter()
            val context = closeAfterTest(
                assumingTests(isMultiTenant)
                    .addCommandDispatcher(waiter)
                    .build()
            )
            val stand = context.stand()
            val topic = requestFactory.topic().allOf(OrderPlaced::class.java)
            val callback = MemoizeSubscriptionCallback()
            subscribeAndActivate(stand, topic, callback)

            val orderId = OrderId.generate()
            val placeOrder = PlaceOrder.newBuilder()
                .setId(orderId)
                .build()
            val command = requestFactory.command().create(placeOrder)

            waiter.ordersPlaced() shouldBe 0
            context.commandBus().post(command, noOpObserver())
            waiter.ordersPlaced() shouldBe 1

            val observed = callback.newEvent().shouldNotBeNull()
            val expected = OrderPlaced.newBuilder()
                .setId(orderId)
                .build()
            observed.enclosedMessage() shouldBe expected
        }
    }

    @Test
    fun `trigger subscription callbacks matching by ID`() {
        val repository = CustomerAggregateRepository()
        val stand = createStand(repository)
        val allCustomers = generateCustomers(11).toList()
        val sampleCustomers = allCustomers.take(10)
        val someCustomers = requestFactory.topic()
            .select(Customer::class.java)
            .byId(ids(sampleCustomers))
            .build()
        val callbackStates = mutableSetOf<Customer>()
        val callback = object : MemoizeSubscriptionCallback() {
            override fun accept(update: SubscriptionUpdate) {
                super.accept(update)
                callbackStates.add(update.state(0) as Customer)
            }
        }
        subscribeAndActivate(stand, someCustomers, callback)

        // The last customer is not selected, so its update must not reach the callback.
        allCustomers.forEach { customer ->
            val customerId = customer.id
            val entity = aggregateOfClass(CustomerAggregate::class.java)
                .withId(customerId)
                .withState(customer)
                .withVersion(1)
                .build()
            stand.post(entity, repository.lifecycleOf(customerId))
        }

        callbackStates shouldBe sampleCustomers.toSet()
    }

    @Test
    fun `allow cancelling subscriptions`() {
        val repository = CustomerAggregateRepository()
        val stand = createStand(repository)
        val allCustomers = requestFactory.topic().allOf(Customer::class.java)
        val callback = MemoizeSubscriptionCallback()
        val subscription = subscribeAndActivate(stand, allCustomers, callback)

        stand.cancel(subscription, noOpObserver())

        assertNoUpdates(stand, repository, callback)
    }

    @Test
    fun `allow cancelling a subscription with modified properties but the same ID`() {
        val repository = CustomerAggregateRepository()
        val stand = createStand(repository)
        val allCustomers = requestFactory.topic().allOf(Customer::class.java)
        val callback = MemoizeSubscriptionCallback()
        val subscription = subscribeAndActivate(stand, allCustomers, callback)

        val modifiedSubscription = resetTimestamp(subscription)
        stand.cancel(modifiedSubscription, noOpObserver())

        assertNoUpdates(stand, repository, callback)
    }

    @Test
    fun `fail if cancelling non-existent subscription`() {
        val stand = createStand()
        val nonExistingSubscription = Subscription.newBuilder()
            .setId(Subscriptions.generateId())
            .setTopic(requestFactory.topic().allOf(Customer::class.java))
            .build()

        shouldThrow<UnsupportedRequestException> {
            stand.cancel(nonExistingSubscription, noOpObserver())
        }
    }

    @Test
    fun `trigger each subscription callback once for multiple subscriptions`() {
        val repository = CustomerAggregateRepository()
        val stand = createStand(repository)
        val allCustomers = Targets.allOf(Customer::class.java)
        val callbacks = (1..TOTAL_CALLBACKS).map { subscribeWithCallback(stand, allCustomers) }

        val customer = generateCustomers(1).first()
        val customerId = customer.id
        val entity = aggregateOfClass(CustomerAggregate::class.java)
            .withId(customerId)
            .withState(customer)
            .withVersion(1)
            .build()
        stand.post(entity, repository.lifecycleOf(customerId))

        val packedState = pack(customer)
        callbacks.forEach { callback ->
            callback.newEntityState() shouldBe packedState
            callback.countAcceptedUpdates() shouldBe 1
        }
    }

    @Test
    fun `not trigger subscription callbacks in case of another type criterion mismatch`() {
        val repository = CustomerAggregateRepository()
        val stand = createStand(repository, StandTestProjectionRepository())
        val allProjects = Targets.allOf(Project::class.java)
        val callback = subscribeWithCallback(stand, allProjects)
        val customer = einCustomer()
        val customerId = customer.id
        val entity = aggregateOfClass(CustomerAggregate::class.java)
            .withId(customerId)
            .withState(customer)
            .withVersion(1)
            .build()

        stand.post(entity, repository.lifecycleOf(customerId))

        callback.countAcceptedUpdates() shouldBe 0
    }

    @Test
    fun `query 'AggregateRepository' for aggregate states`() {
        val stand = Stand.newBuilder()
            .setMultiTenant(isMultiTenant)
            .build()
        val repository = CustomerAggregateRepository()
        closeAfterTest(assumingTests().add(repository).build())
        stand.registerTypeSupplier(repository)
        val query = Customer.query()
            .firstName().`is`("George")
            .build(transformWith(requestFactory.query()))

        stand.execute(query, noOpObserver())

        repository.memoizedFilters().shouldBePresent() shouldBe query.filters()
        repository.memoizedFormat().shouldBePresent() shouldBe query.format
    }

    @Nested inner class
    `refuse a query` {

        @Test
        fun `if querying unknown type`() {
            val stand = Stand.newBuilder()
                .setMultiTenant(isMultiTenant)
                .build()
            checkTypesEmpty(stand)

            // Customer type was NOT registered.
            // So create a query for an unknown type.
            val readAllCustomers = requestFactory.query().all(Customer::class.java)
            val exception = shouldThrow<UnsupportedRequestException> {
                stand.execute(readAllCustomers, noOpObserver())
            }
            exception.request shouldBe readAllCustomers
        }

        @Test
        fun `if invalid query message is passed`() {
            val stand = createStand()
            val invalidQuery = Query.getDefaultInstance()

            val exception = shouldThrow<InvalidRequestException> {
                stand.execute(invalidQuery, noOpObserver())
            }
            exception.request shouldBe invalidQuery
            exception.validationError().isNotDefault().shouldBeTrue()
        }
    }

    @Nested inner class
    `refuse a topic` {

        @Test
        fun `if subscribing to unknown type changes`() {
            val stand = Stand.newBuilder()
                .setMultiTenant(isMultiTenant)
                .build()
            checkTypesEmpty(stand)

            // Project type was NOT registered.
            // So create a topic for an unknown type.
            val allProjectsTopic = requestFactory.topic().allOf(Project::class.java)
            val subscription = Subscriptions.from(allProjectsTopic)
            val exception = shouldThrow<UnsupportedRequestException> {
                stand.subscribe(subscription, setOf(0))
            }
            exception.request shouldBe allProjectsTopic
        }

        @Test
        fun `if invalid topic message is passed`() {
            val stand = createStand()
            val invalidTopic = Topic.getDefaultInstance()
            val subscription = Subscription.newBuilder()
                .setId(Subscriptions.generateId())
                .setTopic(invalidTopic)
                .buildPartial()

            val exception = shouldThrow<InvalidRequestException> {
                stand.subscribe(subscription, setOf())
            }
            exception.request shouldBe invalidTopic
            exception.validationError().isNotDefault().shouldBeTrue()
        }
    }

    @Nested inner class
    `refuse a subscription` {

        @Test
        fun `on activation, if the 'Stand' does not have it`() {
            val stand = createStand()
            val subscription = customersSubscription()

            val exception = shouldThrow<UnsupportedRequestException> {
                stand.activate(subscription, emptyUpdateCallback(), noOpObserver())
            }
            exception.request shouldBe subscription

            // The target is served, so the subscription is accepted once the `Stand` has it.
            stand.subscribe(subscription, setOf(0))
            shouldNotThrowAny {
                stand.activate(subscription, emptyUpdateCallback(), noOpObserver())
            }
        }

        @Test
        fun `on cancellation, if the 'Stand' does not have it`() {
            val stand = createStand()
            val subscription = customersSubscription()

            val exception = shouldThrow<UnsupportedRequestException> {
                stand.cancel(subscription, noOpObserver())
            }
            exception.request shouldBe subscription

            // The target is served, so the subscription is accepted once the `Stand` has it.
            stand.subscribe(subscription, setOf(0))
            shouldNotThrowAny {
                stand.cancel(subscription, noOpObserver())
            }
        }

        @Test
        fun `if invalid subscription message is passed on activation`() {
            val stand = createStand()
            val invalidSubscription = Subscription.getDefaultInstance()

            val exception = shouldThrow<InvalidRequestException> {
                stand.activate(invalidSubscription, emptyUpdateCallback(), noOpObserver())
            }
            verifyInvalidSubscription(invalidSubscription, exception)
        }

        @Test
        fun `if invalid subscription message is passed on cancel`() {
            val stand = createStand()
            val invalidSubscription = Subscription.getDefaultInstance()

            val exception = shouldThrow<InvalidRequestException> {
                stand.cancel(invalidSubscription, noOpObserver())
            }
            verifyInvalidSubscription(invalidSubscription, exception)
        }

        private fun verifyInvalidSubscription(
            invalidSubscription: Subscription,
            exception: InvalidRequestException
        ) {
            exception.request shouldBe invalidSubscription
            exception.validationError().isNotDefault().shouldBeTrue()
        }

        /**
         * Creates a subscription to all the customers, whose repository the `Stand`
         * of [createStand] has.
         */
        private fun customersSubscription(): Subscription {
            val allCustomersTopic = requestFactory.topic().allOf(Customer::class.java)
            return Subscription.newBuilder()
                .setId(Subscriptions.generateId())
                .setTopic(allCustomersTopic)
                .build()
        }
    }

    /**
     * Creates the `Stand` of a context with the repositories of the customers and
     * the projects.
     */
    private fun createStand(): Stand = closeAfterTest(newContext(isMultiTenant)).stand()

    /**
     * Creates the `Stand` of a context with the given repositories only.
     */
    private fun createStand(vararg repositories: Repository<*, *>): Stand =
        closeAfterTest(newContext(isMultiTenant, *repositories)).stand()

    private fun subscribeWithCallback(stand: Stand, target: Target): MemoizeSubscriptionCallback {
        val callback = MemoizeSubscriptionCallback()
        val topic = requestFactory.topic().forTarget(target)
        subscribeAndActivate(stand, topic, callback)
        callback.newEntityState().shouldBeNull()
        return callback
    }

    private fun checkReadingProjectsById(numberOfProjects: Int) {
        // Define the types and values used as a test data.
        val sampleProjects = mutableMapOf<ProjectId, Project>()
        appendWithGeneratedProjects(sampleProjects, numberOfProjects)

        val projectionRepository = StandTestProjectionRepository()
        setupExpectedFindAllBehaviour(projectionRepository, sampleProjects)

        val stand = standWithRepo(projectionRepository)
        val readMultipleProjects = Project.query()
            .id().`in`(sampleProjects.keys)
            .build(transformWith(requestFactory.query()))
        val responseObserver = MemoizeQueryResponseObserver()

        stand.execute(readMultipleProjects, responseObserver)

        val messageList = checkAndGetMessageList(responseObserver)
        messageList.size shouldBe sampleProjects.size
        val allProjects = sampleProjects.values
        messageList.forEach { record ->
            allProjects shouldContain unpack(record.state, Project::class.java)
        }
    }

    private fun standWithRepo(projectionRepository: ProjectionRepository<*, *, *>): Stand {
        val stand = createStand()
        stand.registerTypeSupplier(projectionRepository)
        return stand
    }

    private companion object {

        const val TOTAL_PROJECTS_FOR_BATCH_READING = 10

        /**
         * The number of subscriptions to one type that check each gets one update.
         */
        const val TOTAL_CALLBACKS = 100

        /**
         * Posts a new state of a customer, and checks the given callback does not get it.
         */
        fun assertNoUpdates(
            stand: Stand,
            repository: CustomerAggregateRepository,
            callback: MemoizeSubscriptionCallback
        ) {
            val customer = generateCustomers(1).first()
            val customerId = customer.id
            val entity = aggregateOfClass(CustomerAggregate::class.java)
                .withId(customerId)
                .withState(customer)
                .withVersion(1)
                .build()
            stand.post(entity, repository.lifecycleOf(customerId))

            callback.newEntityState().shouldBeNull()
        }
    }
}
