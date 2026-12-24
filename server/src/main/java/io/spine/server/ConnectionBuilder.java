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

import org.jspecify.annotations.Nullable;

import java.util.Optional;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;

/**
 * Abstract base for builders of objects that depend on or expose server-side gRPC objects.
 *
 * <p>A gRPC server can be exposed at a given port or in-process with a given name. In-process
 * arrangements, while being fully-featured, are used primarily for testing.
 *
 * @see io.grpc.inprocess.InProcessChannelBuilder
 * @see io.grpc.inprocess.InProcessServerBuilder
 */
public abstract class ConnectionBuilder {

    private final @Nullable Integer port;
    private final @Nullable String serverName;

    ConnectionBuilder(@Nullable Integer port, @Nullable String serverName) {
        if (port != null) {
            checkArgument(serverName == null,
                          "`serverName` must be `null` if `port` is defined.");
            this.port = port;
            this.serverName = null;
        } else {
            checkArgument(serverName != null,
                          "Either `port` or `serverName` must be defined.");
            this.serverName = serverName;
            this.port = null;
        }
    }

    /**
     * Checks whether the port has been configured.
     *
     * @return {@code true} if the port was set, {@code false} otherwise
     */
    public final boolean hasPort() {
        return port != null;
    }

    /**
     * Obtains the port of the connection.
     *
     * @return the port
     * @throws NullPointerException if the port was not set (in-process connection)
     */
    public final int getPort() {
        checkNotNull(port);
        return port;
    }

    /**
     * Obtains the port of the connection, or empty {@code Optional} for in-process connection.
     *
     * @deprecated Use {@link #getPort()} and {@link #hasPort()} instead.
     * @see #serverName()
     */
    @Deprecated
    public final Optional<Integer> port() {
        return Optional.ofNullable(port);
    }

    /**
     * Checks whether the server name has been configured.
     *
     * @return {@code true} if the server name was set, {@code false} otherwise
     */
    public final boolean hasServerName() {
        return serverName != null;
    }

    /**
     * Obtains the name of the in-process connection.
     *
     * @return the server name
     * @throws NullPointerException if the server name was not set (port-based connection)
     */
    public final String getServerName() {
        return checkNotNull(serverName);
    }

    /**
     * Obtains the name of the in-process connection, or empty {@code Optional} if the connection
     * is made via a port.
     *
     * @deprecated Use {@link #getServerName()} and {@link #hasServerName()} instead.
     * @see #port()
     */
    @Deprecated
    public final Optional<String> serverName() {
        return Optional.ofNullable(serverName);
    }
}
