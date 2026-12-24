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

package io.spine.server.integration;

import com.google.common.testing.NullPointerTester;
import io.spine.core.BoundedContextName;
import io.spine.core.Command;
import io.spine.core.Event;
import io.spine.testing.UtilityClassTest;
import org.junit.jupiter.api.DisplayName;

import static com.google.common.testing.NullPointerTester.Visibility.PACKAGE;

@DisplayName("`ExternalMessages` utility should")
class ExternalMessagesTest extends UtilityClassTest<ExternalMessages> {

    ExternalMessagesTest() {
        super(ExternalMessages.class, PACKAGE);
    }

    @Override
    protected void configure(NullPointerTester tester) {
        super.configure(tester);
        tester.setDefault(BoundedContextName.class, BoundedContextName.getDefaultInstance())
              .setDefault(Event.class, Event.getDefaultInstance())
              .setDefault(Command.class, Command.getDefaultInstance())
              .setDefault(ExternalEventsWanted.class,
                          ExternalEventsWanted.getDefaultInstance())
              .setDefault(BoundedContextOnline.class,
                          BoundedContextOnline.getDefaultInstance());
    }
}
