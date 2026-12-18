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

package io.spine.server.model.given.filter;

import io.spine.core.Subscribe;
import io.spine.core.Where;

import java.lang.reflect.Method;

import static io.spine.util.Exceptions.illegalStateWithCauseOf;

/**
 * Test environment class that declares filtering and non-filtering subscriber methods.
 *
 * @see io.spine.server.model.ArgumentFilterTest
 */
public class Bucket {

    private long peas;
    private long other;

    public static Method onlyPeas() {
        return method("onlyPeas");
    }

    public static Method everythingElse() {
        return method("everythingElse");
    }

    @Subscribe
    void onlyPeas(@Where(field = "kind", equals = "PEA") BeanAdded e) {
        peas = peas + e.getNumber();
    }

    @Subscribe
    void everythingElse(BeanAdded e) {
        other = other + e.getNumber();
    }

    private static Method method(String name) {
        try {
            return Bucket.class.getDeclaredMethod(name, BeanAdded.class);
        } catch (NoSuchMethodException e) {
            throw illegalStateWithCauseOf(e);
        }
    }
}
