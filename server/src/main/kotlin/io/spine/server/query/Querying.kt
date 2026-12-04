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

package io.spine.server.query

import io.spine.base.EntityState

/**
 * A component capable of querying states of views.
 */
public interface Querying {

    /**
     * Creates a [QueryingClient] to find views of the given entity state class.
     *
     * The states that the client finds pass
     * the [read-side filters][io.spine.server.stand.ReadSideFilter] of the Bounded Context
     * that the client reads from.
     *
     * This method is targeted for Java API users. If you use Kotlin, see the no-param overload for
     * prettier code.
     */
    public fun <P : EntityState<*>> select(type: Class<P>): QueryingClient<P>
}

/**
 * Creates a [QueryingClient] to find views of the given entity state type.
 *
 * This overload is for Kotlin API users. Java users cannot access `inline` methods. As the method
 * is `inline`, it cannot be declared inside the interface. Thus, we use an extension method for
 * this overload.
 */
public inline fun <reified P : EntityState<*>> Querying.select(): QueryingClient<P> {
    val cls = P::class.java
    return select(cls)
}
