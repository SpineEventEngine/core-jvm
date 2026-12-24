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

package io.spine.server.event.model;

import io.spine.server.event.React;
import io.spine.server.event.given.InvalidReactor;
import io.spine.server.event.given.ValidReactor;
import io.spine.server.model.ReceptorSignatureTest;
import org.junit.jupiter.api.DisplayName;

import java.lang.reflect.Method;
import java.util.stream.Stream;

@DisplayName("`EventReactorSignature` should")
class EventReactorSignatureTest extends ReceptorSignatureTest<EventReactorSignature> {

    @Override
    protected Stream<Method> validMethods() {
        return methodsAnnotatedWith(React.class, ValidReactor.class).stream();
    }

    @Override
    protected Stream<Method> invalidMethods() {
        return methodsAnnotatedWith(React.class, InvalidReactor.class).stream();
    }

    @Override
    protected EventReactorSignature signature() {
        return new EventReactorSignature();
    }
}
