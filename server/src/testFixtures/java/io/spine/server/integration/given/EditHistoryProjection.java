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

import io.spine.core.Subscribe;
import io.spine.server.integration.DocumentId;
import io.spine.server.integration.Edit;
import io.spine.server.integration.EditHistory;
import io.spine.server.integration.TextEdited;
import io.spine.server.integration.UserDeleted;
import io.spine.server.projection.Projection;

import java.util.ArrayList;
import java.util.List;

public class EditHistoryProjection
        extends Projection<DocumentId, EditHistory, EditHistory.Builder> {

    @Subscribe
    void on(TextEdited event) {
        builder()
                .addEdit(event.getEdit());
    }

    @Subscribe
    void on(UserDeleted event) {
        List<Edit> list = new ArrayList<>(builder().getEditList());
        list.removeIf(edit -> edit.getEditor().equals(event.getUser()));
        builder()
                .clearEdit()
                .addAllEdit(list);
    }
}
