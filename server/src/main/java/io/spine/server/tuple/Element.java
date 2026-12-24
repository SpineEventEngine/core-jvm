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

package io.spine.server.tuple;

import com.google.protobuf.Empty;
import com.google.protobuf.Message;
import io.spine.base.EventMessage;
import io.spine.server.event.NoReaction;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;
import java.util.Optional;

import static io.spine.type.Classes.sourceName;
import static io.spine.util.Exceptions.newIllegalArgumentException;
import static io.spine.util.Preconditions2.checkNotDefaultArg;

/**
 * An element of a tuple.
 *
 * <p>Can hold either an {@link EventMessage}, or {@link Optional} message, or an instance of
 * {@link Either}.
 */
final class Element implements Serializable {

    @Serial
    private static final long serialVersionUID = 0L;

    private Object value;
    private Type type;

    /**
     * Creates a tuple element with a value that can be {@link Message},
     * {@link Optional}, or {@link Either}.
     */
    @SuppressWarnings("ChainOfInstanceofChecks")
    Element(Object value) {
        if (value instanceof Either) {
            this.type = Type.EITHER;
        } else if (value instanceof Optional) {
            this.type = Type.OPTIONAL;
        } else if (value instanceof Message message) {
            // Treat `NoReaction` as a special case, allowing its default instance
            // so that `Just<NoReaction>` is possible.
            if (!(value instanceof NoReaction)) {
                checkNotDefault(message);
            }
            this.type = Type.MESSAGE;
        } else {
            throw newIllegalArgumentException(
                    "Tuple element of unsupported type passed: `%s`.", value
            );
        }

        this.value = value;
    }

    /**
     * Obtains the value of the element by its index and casts it to the type {@code <T>}.
     */
    @SuppressWarnings("TypeParameterUnusedInFormals") // See Javadoc.
    static <T> T value(Tuple tuple, IndexOf index) {
        @SuppressWarnings("unchecked") // The caller is responsible for the correct type.
        var value = (T) tuple.get(index.value());
        return value;
    }

    /**
     * Ensures that the passed message is not default or is an instance of {@link Empty}.
     */
    private static void checkNotDefault(Message value) {
        checkNotDefaultArg(
                value,
                "Tuples cannot contain default values. Default value of `%s` encountered.",
                sourceName(value.getClass())
        );
    }

    Object value() {
        return this.value;
    }

    Message toMessage() {
        return switch (type) {
            case MESSAGE -> (Message) value;
            case EITHER -> ((Either) value).value();
            case OPTIONAL -> {
                var optional = (Optional<?>) value;
                var result = optional.map(o -> (Message) o)
                                     .orElseGet(Empty::getDefaultInstance);
                yield result;
            }
        };
    }

    @Serial
    private void writeObject(ObjectOutputStream out) throws IOException {
        out.writeObject(type);
        final Serializable obj;
        if (type != Type.OPTIONAL) {
            obj = (Serializable) value;
            out.writeObject(obj);
        } else /* (type == Type.OPTIONAL) */ {
            var optionalValue = (Optional<?>) value;
            obj = (Serializable) optionalValue.orElse(null);
        }
        out.writeObject(obj);
    }

    @Serial
    private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
        type = (Type) in.readObject();
        if (type == Type.OPTIONAL) {
            value = Optional.ofNullable(in.readObject());
        }
        if (type != Type.OPTIONAL) {
            value = in.readObject();
        }
    }

    @SuppressWarnings("NonFinalFieldReferencedInHashCode")
        // The fields are non-final to support serialization.
        // Otherwise, they are set only in the constructor.
    @Override
    public int hashCode() {
        return Objects.hash(value, type);
    }

    @SuppressWarnings("NonFinalFieldReferenceInEquals")
        // The fields are non-final to support serialization.
        // Otherwise, they are set only in the constructor.
    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Element other)) {
            return false;
        }
        return Objects.equals(this.value, other.value)
                && this.type == other.type;
    }

    private enum Type {
        MESSAGE,
        OPTIONAL,
        EITHER
    }

    interface AValue<T extends Message> {
        /**
         * Obtains the first element of the tuple.
         */
        T getA();

        /**
         * Tells whether the first element of the tuple is set.
         */
        boolean hasA();
    }

    /**
     * A marker interface for a tuple element whose value can be
     * {@link java.util.Optional Optional}.
     */
    interface OptionalValue {
    }

    interface BValue<T> extends OptionalValue {
        /**
         * Obtains the second element of the tuple.
         */
        T getB();

        /**
         * Tells whether the second element of the tuple is set.
         */
        boolean hasB();
    }

    interface CValue<T> extends OptionalValue {
        /**
         * Obtains the third element of the tuple.
         */
        T getC();

        /**
         * Tells whether the third element of the tuple is set.
         */
        boolean hasC();
    }

    interface DValue<T> extends OptionalValue {
        /**
         * Obtains the fourth element of the tuple.
         */
        T getD();

        /**
         * Tells whether the fourth element of the tuple is set.
         */
        boolean hasD();
    }

    interface EValue<T> extends OptionalValue {
        /**
         * Obtains the fifth element of the tuple.
         */
        T getE();

        /**
         * Tells whether the fifth element of the tuple is set.
         */
        boolean hasE();
    }
}
