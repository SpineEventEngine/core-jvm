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

package io.spine.testing.core.given;

import io.spine.base.Time;
import io.spine.core.Version;
import io.spine.core.Versions;

/**
 * Utilities for using {@link Version}s in tests.
 */
public final class GivenVersion {

    /** Prevent instantiation of this utility class. */
    private GivenVersion() {
    }

    /**
     * Creates {@link Version} with the passed number and current time.
     */
    public static Version withNumber(int number) {
        return Versions.newVersion(number, Time.currentTime());
    }
}
