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

import io.spine.core.CommandContext;
import io.spine.core.EventContext;
import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.server.event.React;
import io.spine.server.integration.CreateDocument;
import io.spine.server.integration.Document;
import io.spine.server.integration.DocumentCreated;
import io.spine.server.integration.DocumentId;
import io.spine.server.integration.DocumentImported;
import io.spine.server.integration.Edit;
import io.spine.server.integration.EditText;
import io.spine.server.integration.OpenOfficeDocumentUploaded;
import io.spine.server.integration.TextEdited;
import io.spine.server.tuple.Pair;
import io.spine.time.Now;

/**
 * A test aggregate representing a {@code Document}.
 *
 * <p>Used for testing event posting via {@link io.spine.server.integration.EventFunnel}.
 */
public class DocumentAggregate extends Aggregate<DocumentId, Document, Document.Builder> {

    @Assign
    DocumentCreated handle(CreateDocument command, CommandContext context) {
        var event = DocumentCreated
                .newBuilder()
                .setId(command.getId())
                .setOwner(context.actor())
                .setWhenCreated(Now.get().asLocalDateTime())
                .build();
        applyDocumentCreated(event);
        return event;
    }

    @Assign
    TextEdited handle(EditText command, CommandContext context) {
        var edit = Edit.newBuilder()
                .setEditor(context.actor())
                .setPosition(command.getPosition())
                .setTextAdded(command.getNewText())
                .setCharsDeleted(command.getCharsToDelete())
                .build();
        var event = TextEdited.newBuilder()
                .setId(command.getId())
                .setEdit(edit)
                .build();
        applyTextEdited(event);
        return event;
    }

    /**
     * Reacts on an external {@code OpenOfficeDocumentUploaded} event with
     * a {@code DocumentImported} event.
     *
     * <p>This flow is intentionally complex so that the aggregate reacts to both external and
     * domestic events.
     */
    @React
    DocumentImported on(OpenOfficeDocumentUploaded event, EventContext context) {
        return DocumentImported
                .newBuilder()
                .setId(event.getId())
                .setOwner(context.actor())
                .setText(event.getText())
                .setWhenUploaded(Now.get().asLocalDateTime())
                .build();
    }

    @React
    Pair<DocumentCreated, TextEdited> on(DocumentImported event) {
        var documentId = event.getId();
        var user = event.getOwner();
        var when = event.getWhenUploaded();
        var created = DocumentCreated.newBuilder()
                .setId(documentId)
                .setWhenCreated(when)
                .setOwner(user)
                .build();
        var edit = Edit.newBuilder()
                .setEditor(user)
                .setPosition(0)
                .setTextAdded(event.getText())
                .build();
        var edited = TextEdited.newBuilder()
                .setId(documentId)
                .setEdit(edit)
                .build();
        applyDocumentCreated(created);
        applyTextEdited(edited);
        return Pair.of(created, edited);
    }

    /**
     * Applies the state change carried by a {@link DocumentCreated} event to {@code builder()}.
     *
     * <p>Since the event-sourcing cutover the aggregate no longer replays events through
     * {@code @Apply} appliers; each emitting receptor mutates the state directly. As
     * {@code DocumentCreated} is emitted both while handling {@link CreateDocument} and while
     * reacting to {@link DocumentImported}, the shared mutation lives here.
     */
    private void applyDocumentCreated(DocumentCreated e) {
        builder()
                .setOwner(e.getOwner())
                .setLastEdit(e.getWhenCreated());
    }

    /**
     * Applies the state change carried by a {@link TextEdited} event to {@code builder()}.
     *
     * <p>{@code TextEdited} is emitted both while handling {@link EditText} and while reacting to
     * {@link DocumentImported}, so the shared splice logic lives here.
     */
    private void applyTextEdited(TextEdited e) {
        var edit = e.getEdit();
        var text = builder().getText();
        var position = edit.getPosition();
        var start = text.substring(0, position);
        var end = text.substring(position);
        var deletedCount = edit.getCharsDeleted();
        if (deletedCount > 0) {
            end = end.substring(deletedCount);
        }
        var resultText = start + edit.getTextAdded() + end;
        builder().setText(resultText);
    }
}
