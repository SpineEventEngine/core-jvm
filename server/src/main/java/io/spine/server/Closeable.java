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

package io.spine.server;

import static com.google.common.base.Preconditions.checkState;

/**
 * Base interface for server-side objects that may hold resources that need to be released
 * at the end of the lifecycle of the object.
 *
 * <p>Unlike {@link AutoCloseable}, this interface is designed for long-lived objects
 * that are not expected to be used in try-with-resources statements.
 * Examples include {@link BoundedContext},
 * {@link io.spine.server.storage.StorageFactory StorageFactory}, and other
 * infrastructure components that typically live for the duration of the application.
 *
 * <p>A class will benefit from implementing <em>this</em> interface if it needs to
 * see if the instance is {@linkplain #isOpen() open} prior to making other calls.
 *
 * @see #isOpen()
 * @see #checkOpen()
 */
public interface Closeable extends java.io.Closeable {

    /**
     * Tells if the object is still open.
     *
     * <p>Implementations must return {@code false} after {@link #close()} is invoked.
     */
    boolean isOpen();

    /**
     * Releases the resources held by this object.
     *
     * <p>Unlike {@link AutoCloseable#close()}, this method does not throw a checked exception.
     */
    @Override
    void close();

    /**
     * Ensures that the object is {@linkplain #isOpen() open}.
     *
     * @throws IllegalStateException otherwise
     */
    default void checkOpen() throws IllegalStateException {
        checkState(isOpen(), "`%s` is already closed.", this);
    }

    /**
     * Performs the release of the resources held by this object only if it is still open.
     * Otherwise, does nothing.
     *
     * @throws IllegalStateException
     *          if an exception occurs on {@link #close()}
     */
    default void closeIfOpen() {
        if (isOpen()) {
            close();
        }
    }
}
