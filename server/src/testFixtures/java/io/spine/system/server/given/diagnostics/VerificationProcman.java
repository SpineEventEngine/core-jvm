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

import io.spine.core.UserId;
import io.spine.net.EmailAddress;
import io.spine.server.command.Assign;
import io.spine.server.procman.ProcessManager;
import io.spine.system.server.test.StartVerification;
import io.spine.system.server.test.VerificationEmailSent;
import io.spine.test.diagnostics.Verification;

import static io.spine.test.diagnostics.Verification.Status.EMAIL_SENT;

public class VerificationProcman
        extends ProcessManager<UserId, Verification, Verification.Builder> {

    @Assign
    VerificationEmailSent handle(StartVerification command) {
        builder().setUserId(command.getUserId())
                 .setEmail(EmailAddress.getDefaultInstance())
                 .setStatus(EMAIL_SENT);
        return VerificationEmailSent
                .newBuilder()
                .setUserId(command.getUserId())
                .setAddress(command.getAddress())
                .build();
    }
}
