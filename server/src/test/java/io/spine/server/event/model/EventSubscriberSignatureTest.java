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

import io.spine.core.Subscribe;
import io.spine.server.event.model.given.subscriber.InvalidSubscriber;
import io.spine.server.event.model.given.subscriber.ValidSubscriber;
import io.spine.server.model.ReceptorSignatureTest;
import org.junit.jupiter.api.DisplayName;

import java.lang.reflect.Method;
import java.util.stream.Stream;

@DisplayName("`EventSubscriberSignature` should")
class EventSubscriberSignatureTest extends ReceptorSignatureTest<SubscriberSignature> {

    @Override
    protected Stream<Method> validMethods() {
        return methodsAnnotatedWith(Subscribe.class, ValidSubscriber.class).stream();
    }

    @Override
    protected Stream<Method> invalidMethods() {
        return methodsAnnotatedWith(Subscribe.class, InvalidSubscriber.class).stream();
    }

    @Override
    protected SubscriberSignature signature() {
        return new SubscriberSignature();
    }
}
