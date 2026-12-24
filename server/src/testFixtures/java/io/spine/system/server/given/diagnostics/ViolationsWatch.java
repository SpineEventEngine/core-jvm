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

package io.spine.system.server.given.diagnostics;

import com.google.errorprone.annotations.OverridingMethodsMustInvokeSuper;
import com.google.protobuf.StringValue;
import io.spine.core.Subscribe;
import io.spine.core.Where;
import io.spine.server.projection.Projection;
import io.spine.server.projection.ProjectionRepository;
import io.spine.server.route.EventRouting;
import io.spine.system.server.ConstraintViolated;
import io.spine.system.server.test.InvalidText;
import io.spine.system.server.test.WatchId;

import static com.google.common.base.Preconditions.checkArgument;
import static io.spine.protobuf.AnyPacker.unpack;
import static io.spine.server.route.EventRoute.withId;
import static io.spine.string.TemplateStrings.format;

/**
 * A projection that stores contents of invalid {@link TextValidated} events.
 */
public final class ViolationsWatch extends Projection<WatchId, InvalidText, InvalidText.Builder> {

    public static final WatchId DEFAULT = WatchId.generate();
    private static final String LAST_MESSAGE_TYPE_PATH = "last_message.type_name";

    @Subscribe
    void onInvalidText(
            @Where(field = LAST_MESSAGE_TYPE_PATH,
                   equals = "spine.system.server.test.TextValidated")
            ConstraintViolated event) {
        var violations = event.getViolationList();
        checkArgument(violations.size() == 1);
        var violation = violations.get(0);
        var value = unpack(violation.getFieldValue());
        checkArgument(value instanceof StringValue);
        @SuppressWarnings("OverlyStrongTypeCast") // OrBuilder
        var stringValue = ((StringValue) value).getValue();
        builder().setInvalidText(stringValue);
    }

    @Subscribe
    void onInvalidVerification(
            @Where(field = LAST_MESSAGE_TYPE_PATH,
                   equals = "spine.system.server.test.StartVerification")
            ConstraintViolated event) {
        var violations = event.getViolationList();
        checkArgument(violations.size() == 1);
        var violation = violations.get(0);
        builder().setErrorMessage(format(violation.getMessage()));
    }

    public static final class Repository
            extends ProjectionRepository<WatchId, ViolationsWatch, InvalidText> {

        @OverridingMethodsMustInvokeSuper
        @Override
        protected void setupEventRouting(EventRouting<WatchId> routing) {
            super.setupEventRouting(routing);
            routing.route(ConstraintViolated.class, (m, c) -> withId(DEFAULT));
        }
    }
}
