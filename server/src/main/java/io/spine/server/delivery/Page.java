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

import com.google.common.collect.ImmutableList;
import io.spine.annotation.SPI;

import java.util.Optional;

/**
 * A page of messages obtained from a sharded storage in a read operation.
 *
 * @param <M>
 *         the type of the messages stored
 */
@SPI
public interface Page<M extends ShardedRecord> {

    /**
     * Obtains the messages of this page.
     *
     * @return the list of page contents
     */
    ImmutableList<M> contents();

    /**
     * Obtains the size of this page.
     *
     * @return non-negative number of items in this page
     */
    int size();

    /**
     * Obtains the next page.
     *
     * @return the next page wrapped into {@code Optional}, or {@code Optional.empty()} if
     *         this page is the last one
     */
    Optional<Page<M>> next();
}
