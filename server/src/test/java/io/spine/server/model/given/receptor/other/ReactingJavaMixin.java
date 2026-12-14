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

package io.spine.server.model.given.receptor.other;

import io.spine.server.event.NoReaction;
import io.spine.server.event.React;
import io.spine.server.model.MisplacedReceptorAnnotationError;
import io.spine.test.procman.event.PmProjectCreated;
import io.spine.test.procman.event.PmProjectStarted;

/**
 * An interface which declares {@code @React} methods: a {@code default} one and
 * an abstract one.
 *
 * <p>The interface is in Java to declare a Java {@code default} method.
 */
// Rejected at runtime.
@SuppressWarnings({MisplacedReceptorAnnotationError.SUPPRESSION_ID, "MisplacedReceptor"})
public interface ReactingJavaMixin {

    @React
    default NoReaction on(PmProjectStarted event) {
        return NoReaction.getDefaultInstance();
    }

    @React
    NoReaction on(PmProjectCreated event);
}
