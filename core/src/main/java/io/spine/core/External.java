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

package io.spine.core;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

/**
 * Marks a receptor parameter as coming from another Bounded Context.
 *
 * @deprecated The annotation has no effect; remove it. A receptor takes
 *         the events of its type no matter which Bounded Context posts them.
 *         A subscriber to an entity state takes the updates of the state from the context
 *         that serves the entity.
 */
@Deprecated
@Retention(RUNTIME)
@Target(PARAMETER)
@Documented
public @interface External {
}
