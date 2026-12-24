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

import com.google.common.testing.NullPointerTester;
import io.spine.test.delivery.Calc;
import io.spine.testing.UtilityClassTest;
import io.spine.type.TypeName;
import org.junit.jupiter.api.DisplayName;

/**
 * Tests of the {@link InboxIds} utility.
 */
@DisplayName("`InboxIds` should")
class InboxIdsTest extends UtilityClassTest<InboxIds> {

    InboxIdsTest() {
        super(InboxIds.class, NullPointerTester.Visibility.PACKAGE);
    }

    @Override
    protected void configure(NullPointerTester tester) {
        super.configure(tester);
        tester.setDefault(InboxId.class, InboxId.getDefaultInstance())
              .setDefault(TypeName.class, TypeName.of(Calc.class));
    }
}
