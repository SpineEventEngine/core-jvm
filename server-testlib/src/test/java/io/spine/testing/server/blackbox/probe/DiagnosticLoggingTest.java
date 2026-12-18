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

package io.spine.testing.server.blackbox.probe;

import com.google.protobuf.Empty;
import com.google.protobuf.Message;
import io.spine.core.MessageId;
import io.spine.testing.server.blackbox.probe.DiagnosticLogging;
import io.spine.type.TypeName;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.logging.Level;
import java.util.logging.Logger;

import static com.google.common.truth.Truth.assertThat;
import static io.spine.base.Identifier.newUuid;
import static io.spine.base.Identifier.pack;
import static java.nio.charset.StandardCharsets.UTF_8;

/**
 * Provides API for testing {@link DiagnosticLogging} functionality.
 */
abstract class DiagnosticLoggingTest {

    private ByteArrayOutputStream output;
    private PrintStream savedErrorStream;
    private PrintStream substituteErrorStream;

    @BeforeEach
    @SuppressWarnings("UseOfSystemOutOrSystemErr")
    void setUpStderr() {
        savedErrorStream = System.err;
        output = new ByteArrayOutputStream();
        substituteErrorStream = new PrintStream(output, true);
        System.setErr(substituteErrorStream);
        logger().setLevel(Level.OFF);
    }

    @AfterEach
    @SuppressWarnings("UseOfSystemOutOrSystemErr")
    void resetStderr() {
        System.err.close();
        System.setErr(savedErrorStream);
        logger().setLevel(Level.ALL);
    }

    /**
     * Ensures the {@code messagePart} has been logged.
     */
    protected void assertLogged(String messagePart) {
        substituteErrorStream.flush();
        assertThat(output.toString(UTF_8))
                .contains(messagePart);
    }

    /**
     * Ensures that the name of the given type has been logged in backticks,
     * without the prefix of a type URL.
     */
    protected void assertTypeNameLogged(Class<? extends Message> type) {
        assertLogged('`' + TypeName.of(type).value() + '`');
    }

    /**
     * Returns the given ID in the form written by the earlier versions of the framework,
     * with a type URL instead of the type name.
     */
    protected static MessageId inEarlierForm(MessageId id) {
        return id.toBuilder()
                .setTypeName("type.spine.io/" + id.getTypeName())
                .build();
    }

    /**
     * Sets up the logger to intercept.
     */
    protected abstract Logger logger();

    /**
     * Creates a random test entity ID of an {@link Empty} type.
     */
    protected static MessageId entity() {
        return MessageId.newBuilder()
                .setId(pack(newUuid()))
                .setTypeName(TypeName.of(Empty.class).value())
                .build();
    }
}
