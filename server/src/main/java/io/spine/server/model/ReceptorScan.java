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

package io.spine.server.model;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.ImmutableSetMultimap;
import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import io.spine.type.MessageClass;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;

import static com.google.common.base.Preconditions.checkNotNull;
import static java.util.Comparator.naturalOrder;
import static java.util.stream.Collectors.joining;

/**
 * Scans a class for receptors by the given {@link ReceptorSignature}.
 *
 * @param <R>
 *         the type of the receptors to find
 */
final class ReceptorScan<R extends Receptor<?, ?, ?>> {

    /**
     * Orders the groups of receptors by the methods which come first in them.
     */
    private static final Comparator<Collection<? extends Receptor<?, ?, ?>>>
            FIRST_METHODS_FIRST =
            Comparator.<Collection<? extends Receptor<?, ?, ?>>, String>comparing(
                    ReceptorScan::firstMethod
            ).thenComparing(ReceptorScan::firstQualifiedMethod);

    private final Class<?> declaringClass;
    private final ReceptorSignature<R, ?> signature;
    private final Multimap<DispatchKey, R> receptors;
    private final Multimap<DispatchKey, R> byFullKey;
    private final Map<MessageClass<?>, Receptor<?, ?, ?>> messageToHandler;

    /**
     * Finds receptors in the scanned class by the given signature.
     *
     * @param <R>
     *         the type of the receptors
     * @param declaringClass
     *         the scanned class
     * @param signature
     *         the receptor {@linkplain ReceptorSignature signature}
     * @return the map with receptors of the given type
     */
    static <R extends Receptor<?, ?, ?>> ImmutableSetMultimap<DispatchKey, R>
    findMethodsBy(Class<?> declaringClass, ReceptorSignature<R, ?> signature) {
        checkNotNull(declaringClass);
        checkNotNull(signature);
        var operation = new ReceptorScan<>(declaringClass, signature);
        var result = operation.perform();
        return result;
    }

    private ReceptorScan(Class<?> declaringClass, ReceptorSignature<R, ?> signature) {
        this.declaringClass = declaringClass;
        this.signature = signature;
        this.receptors = HashMultimap.create();
        this.byFullKey = LinkedHashMultimap.create();
        this.messageToHandler = new HashMap<>();
    }

    /**
     * Performs the operation.
     *
     * <p>Skips bridge methods, since they repeat the annotations of the methods they call.
     * Other synthetic methods are scanned: the Kotlin compiler marks as synthetic the functions
     * annotated with {@code @JvmSynthetic}, which hides them from Java
     * code, but not from the framework. The methods the compilers generate carry no receptor
     * annotations, so the signature skips them.
     *
     * <p>Duplicate receptors are checked after all the methods are scanned, so that
     * the {@link DuplicateReceptorError} lists all the receptors which receive
     * the same messages.
     */
    private ImmutableSetMultimap<DispatchKey, R> perform() {
        var declaredMethods = declaringClass.getDeclaredMethods();
        for (var method : declaredMethods) {
            if (!method.isBridge()) {
                scanMethod(method);
            }
        }
        checkNoDuplicates();
        return ImmutableSetMultimap.copyOf(receptors);
    }

    private void scanMethod(Method method) {
        signature.classify(method)
                 .ifPresent(this::remember);
    }

    private void remember(R receptor) {
        checkForFilterClashes(receptor);
        byFullKey.put(receptor.key(), receptor);
        receptors.put(receptor.key().withoutFilter(), receptor);
    }

    /**
     * Throws {@link DuplicateReceptorError} if more than one receptor has the same
     * dispatch key.
     *
     * <p>The error lists all the receptors with that key. If several keys have more than
     * one receptor, the error tells about the key whose receptors come first when sorted
     * by their methods, so that it does not depend on the order in which reflection
     * returns the methods.
     *
     * <p>The methods are sorted as the error lists them, by their names and the simple
     * names of their parameter types. Two keys can tie in this order when their messages
     * have the same simple name, so the fully qualified names of the parameter types
     * break the tie.
     */
    private void checkNoDuplicates() {
        byFullKey.asMap()
                 .values()
                 .stream()
                 .filter(sameKey -> sameKey.size() > 1)
                 .min(FIRST_METHODS_FIRST)
                 .ifPresent(sameKey -> {
                     throw new DuplicateReceptorError(
                             declaringClass, sameKey, signature.annotation()
                     );
                 });
    }

    /**
     * Obtains the short reference to the method which comes first among the given
     * receptors, as the text of {@link DuplicateReceptorError} lists them.
     */
    private static String firstMethod(Collection<? extends Receptor<?, ?, ?>> receptors) {
        return receptors.stream()
                        .map(receptor -> Methods.shortReference(receptor.rawMethod()))
                        .min(naturalOrder())
                        .orElseThrow();
    }

    /**
     * Obtains the method which comes first among the given receptors, written with
     * the fully qualified names of its parameter types.
     *
     * <p>No two methods of a class have the same name and the same parameter types,
     * so different groups of receptors never tie in this order.
     */
    private static String firstQualifiedMethod(
            Collection<? extends Receptor<?, ?, ?>> receptors) {
        return receptors.stream()
                        .map(receptor -> qualified(receptor.rawMethod()))
                        .min(naturalOrder())
                        .orElseThrow();
    }

    private static String qualified(Method method) {
        var parameters = Arrays.stream(method.getParameterTypes())
                               .map(Class::getName)
                               .collect(joining(", "));
        return method.getName() + '(' + parameters + ')';
    }

    private void checkForFilterClashes(Receptor<?, ?, ?> receptor) {
        var filter = receptor.filter();
        if (filter.acceptsAll()) {
            return;
        }
        var receptorClass = receptor.messageClass();

        // It is OK to keep only the last filtering handler in the map (and not all of them)
        // because filtered fields are required to be the same.
        var existingReceptor = messageToHandler.put(receptorClass, receptor);
        if (existingReceptor != null && !filter.sameField(existingReceptor.filter())) {
            // There is already a receptor for this message class.
            // Check that the field that is used as the condition for filtering is the same.
            // It's not allowed to have filtered receptors by various fields because it
            // makes the dispatching ambiguous: "Do we need to dispatch to this receptor
            // and that receptor too?"
            //
            // We allow multiple receptors for the same message type with filters by
            // different values. It allows to split logic into smaller methods instead of having
            // if-else chains (that branch by different values) inside a bigger receptor method.
            //
            throw new HandlerFieldFilterClashError(
                    declaringClass, receptor.rawMethod(), existingReceptor.rawMethod()
            );
        }
    }
}
