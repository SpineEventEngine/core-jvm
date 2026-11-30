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

package io.spine.server.integration.given;

import io.spine.server.aggregate.AggregateRepository;
import io.spine.server.integration.Document;
import io.spine.server.integration.DocumentId;
import io.spine.server.integration.DocumentImported;
import io.spine.server.integration.OpenOfficeDocumentUploaded;
import io.spine.server.route.EventRouting;

import java.util.Set;

import static io.spine.server.route.EventRoute.withId;
import static java.lang.String.format;

public final class DocumentRepository
        extends AggregateRepository<DocumentId, DocumentAggregate, Document> {

    /**
     * {@inheritDoc}
     *
     * <p>Routes {@link DocumentImported} by the ID of the document, not by the producer ID of
     * the event. The aggregate posts the event itself, and a third-party context may post it too.
     * The producer of the latter is the third-party context, not the document.
     */
    @Override
    protected void setupEventRouting(EventRouting<DocumentId> routing) {
        super.setupEventRouting(routing);
        routing.route(OpenOfficeDocumentUploaded.class,
                      (message, context) -> route(message))
               .route(DocumentImported.class,
                      (message, context) -> withId(message.getId()));
    }

    /**
     * Routes an external event to the instances of {@link DocumentAggregate}.
     *
     * <p>This method includes an explicit call to repository's {@code find(..)} method.
     * This is done to ensure that even in multi-tenant environment such a call
     * is available, meaning that the {@code TenantId} is present in scope
     * of runtime execution context.
     *
     * <p>Corresponding tests are available
     * in {@link io.spine.server.integration.IntegrationBrokerTest IntegrationBrokerTest}.
     *
     * @param event
     *         event to route
     * @return set of identifiers
     */
    private Set<DocumentId> route(OpenOfficeDocumentUploaded event) {
        var id = event.getId();
        var aggregate = find(id);
        if (aggregate.isEmpty()) {
            logger().atDebug().log(() -> format(
                    "`Document` aggregate is not found by ID `%s`. Creating a new instance.", id));
        }
        return withId(id);
    }
}
