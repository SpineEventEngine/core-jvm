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

package io.spine.server.integration

import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldContainExactly
import io.kotest.matchers.nulls.shouldBeNull
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.optional.shouldBePresent
import io.kotest.matchers.shouldBe
import io.spine.base.EventMessage
import io.spine.client.Subscription
import io.spine.client.SubscriptionUpdate
import io.spine.client.Topic
import io.spine.core.ErrorCase.TENANT_ERROR
import io.spine.core.tenantId
import io.spine.grpc.MemoizingObserver
import io.spine.grpc.StreamObservers.memoizingObserver
import io.spine.protobuf.AnyPacker.unpack
import io.spine.server.Application
import io.spine.server.BoundedContextBuilder
import io.spine.server.SubscriptionService
import io.spine.server.application
import io.spine.server.given.errorCase
import io.spine.server.given.updates
import io.spine.server.integration.given.DocumentRepository
import io.spine.server.multiTenantContext
import io.spine.server.serverEnvironment
import io.spine.server.singleTenantContext
import io.spine.testing.client.TestActorRequestFactory
import io.spine.testing.core.given.GivenUserId
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

/**
 * Checks that client subscriptions do not get the events that a [ThirdPartyContext] emits,
 * but get the events that the Bounded Contexts taking such an event post in reaction.
 *
 * Also checks that the tenancy of a third-party context does not make a topic fit
 * the application, as `SubscriptionService` does not see third-party contexts.
 */
@DisplayName("`ThirdPartyContext`, for client subscriptions, should")
internal class ThirdPartyContextSubscriptionSpec {

    private val user = GivenUserId.newUuid()
    private val requests = TestActorRequestFactory(javaClass)
    private val tenant = tenantId { value = "Tenant of a third-party subscription" }

    /**
     * The applications built by the current test, closed after it.
     */
    private val built = mutableListOf<Application>()

    @AfterEach
    fun closeApplications() {
        built.forEach(Application::closeIfOpen)
        built.clear()
    }

    @Test
    fun `not pass the events it emits, while another context reacts to them`() {
        val documents = DocumentRepository()
        val imports = ThirdPartyContext.singleTenant(IMPORTS)
        val app = newApplication(imports, singleTenantContext(DOCUMENTS) { add(documents) })
        val updates = activate(SubscriptionService.of(app), OpenOfficeDocumentUploaded::class.java)
        val event = uploaded()

        imports.emittedEvent(event, user)

        documents.find(event.id).shouldBePresent()
        updates.error.shouldBeNull()
        updates.updates().shouldBeEmpty()
    }

    @Test
    fun `not pass the events it emits, when no context takes them`() {
        val imports = ThirdPartyContext.singleTenant(IMPORTS)
        val app = newApplication(imports, singleTenantContext(DOCUMENTS) {})
        val updates = activate(SubscriptionService.of(app), OpenOfficeDocumentUploaded::class.java)

        imports.emittedEvent(uploaded(), user)

        updates.error.shouldBeNull()
        updates.updates().shouldBeEmpty()
    }

    @Test
    fun `let the events that other contexts post in reaction reach subscribers`() {
        val imports = ThirdPartyContext.singleTenant(IMPORTS)
        val app = newApplication(
            imports,
            singleTenantContext(DOCUMENTS) { add(DocumentRepository()) }
        )
        val updates = activate(SubscriptionService.of(app), DocumentImported::class.java)
        val event = uploaded()

        imports.emittedEvent(event, user)

        updates.error.shouldBeNull()
        updates.events<DocumentImported>().map { it.id } shouldContainExactly listOf(event.id)
    }

    @Test
    fun `not let a topic with a tenant fit an application of single-tenant contexts`() {
        val app = newApplication(
            ThirdPartyContext.multiTenant(IMPORTS),
            singleTenantContext(DOCUMENTS) { add(DocumentRepository()) }
        )
        // Registered, so that only the tenancy of the contexts may refuse the topic.
        app.tenantIndex().keep(tenant)
        val topic = TestActorRequestFactory(javaClass, tenant)
            .topic()
            .allOf(OpenOfficeDocumentUploaded::class.java)

        subscribeFailing(SubscriptionService.of(app), topic).errorCase() shouldBe TENANT_ERROR
    }

    @Test
    fun `not let a topic without a tenant fit an application of multi-tenant contexts`() {
        val app = newApplication(
            ThirdPartyContext.singleTenant(IMPORTS),
            multiTenantContext(DOCUMENTS) { add(DocumentRepository()) }
        )
        val topic = requests.topic().allOf(OpenOfficeDocumentUploaded::class.java)

        subscribeFailing(SubscriptionService.of(app), topic).errorCase() shouldBe TENANT_ERROR
    }

    /**
     * Builds an application of the given third-party context and the context of the given
     * builder. The application is closed after the test.
     */
    private fun newApplication(
        imports: ThirdPartyContext,
        context: BoundedContextBuilder
    ): Application =
        application {
            serverEnvironment = serverEnvironment {}
            add(context)
            add(imports)
        }.also(built::add)

    /**
     * Subscribes to the given topic, expecting the service to refuse it.
     *
     * @return The error of the refusal.
     */
    private fun subscribeFailing(service: SubscriptionService, topic: Topic): Throwable {
        val observer = memoizingObserver<Subscription>()
        service.subscribe(topic, observer)
        observer.responses().shouldBeEmpty()
        return observer.error.shouldNotBeNull()
    }

    /**
     * Subscribes to the events of the given type, and activates the subscription.
     *
     * @return The observer of the subscription updates.
     */
    private fun activate(
        service: SubscriptionService,
        type: Class<out EventMessage>
    ): MemoizingObserver<SubscriptionUpdate> {
        val subscribed = memoizingObserver<Subscription>()
        service.subscribe(requests.topic().allOf(type), subscribed)
        subscribed.error.shouldBeNull()
        val updates = memoizingObserver<SubscriptionUpdate>()
        service.activate(subscribed.firstResponse(), updates)
        return updates
    }

    private companion object {

        const val IMPORTS = "ThirdPartySubscriptionImports"
        const val DOCUMENTS = "ThirdPartySubscriptionDocuments"

        fun uploaded(): OpenOfficeDocumentUploaded =
            openOfficeDocumentUploaded {
                id = DocumentId.generate()
                text = "A document uploaded to a third-party system"
            }

        /**
         * Obtains the events of the given type delivered to the subscriber.
         */
        inline fun <reified E : EventMessage> MemoizingObserver<SubscriptionUpdate>.events() =
            responses()
                .flatMap { it.eventUpdates.eventList }
                .map { unpack(it.message, E::class.java) }
    }
}
