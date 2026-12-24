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

package io.spine.system.server;

import io.spine.core.UserId;
import io.spine.net.EmailAddress;
import io.spine.system.server.given.diagnostics.ValidatedAggregate;
import io.spine.system.server.given.diagnostics.VerificationProcman;
import io.spine.system.server.given.diagnostics.ViolationsWatch;
import io.spine.system.server.test.InvalidText;
import io.spine.system.server.test.StartVerification;
import io.spine.system.server.test.ValidateAndSet;
import io.spine.system.server.test.ValidatedId;
import io.spine.testing.logging.mute.MuteLogging;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.base.Identifier.newUuid;
import static io.spine.system.server.given.diagnostics.ViolationsWatch.DEFAULT;
import static io.spine.testing.server.blackbox.BlackBox.singleTenantWith;

@DisplayName("`ConstraintViolated` should be emitted when")
class ConstraintViolatedTest {

    @Test
    @MuteLogging
    @DisplayName("an entity state is set to an invalid value as a result of an event")
    void afterEvent() {
        try (var context = singleTenantWith(
                     ValidatedAggregate.class,
                     new ViolationsWatch.Repository()
             ).tolerateFailures()
        ) {
            var invalidText = "123-non numerical";
            context.receivesCommand(
                    ValidateAndSet.newBuilder()
                            .setId(ValidatedId.generate())
                            .setTextToValidate(invalidText)
                            .build()
            );
            context.assertEntity(DEFAULT, ViolationsWatch.class)
                   .hasStateThat()
                   .isEqualTo(InvalidText.newBuilder()
                                      .setId(DEFAULT)
                                      .setInvalidText(invalidText)
                                      .buildPartial()
                   );
        }
    }

    @Test
    @MuteLogging
    @DisplayName("an entity state is set to an invalid value as a result of a command")
    void afterCommand() {
        try (var context = singleTenantWith(VerificationProcman.class,
                                            new ViolationsWatch.Repository())
                .tolerateFailures()
        ) {
            context.receivesCommand(
                    StartVerification.newBuilder()
                            .setUserId(UserId.newBuilder().setValue(newUuid()))
                            .setAddress(EmailAddress.newBuilder().setValue("a@b.c"))
                            .build()
            );
            var state = (InvalidText) context.assertEntity(DEFAULT, ViolationsWatch.class)
                                             .actual()
                                             .state();
            var assertErrorMessage = assertThat(state.getErrorMessage());

            // Assert the reference to the invalid field.
            assertErrorMessage.contains("spine.test.diagnostics.Verification.email");
            // Assert the type of the field.
            assertErrorMessage.contains("spine.net.EmailAddress");
            // Assert the text of the error.
            assertErrorMessage.contains("must have a non-default value.");
        }
    }
}
