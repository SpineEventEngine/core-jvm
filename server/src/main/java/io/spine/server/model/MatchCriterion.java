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

import com.google.common.collect.ImmutableSet;
import io.spine.annotation.Internal;
import io.spine.type.Classes;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.Method;
import java.lang.reflect.TypeVariable;
import java.util.Optional;
import java.util.stream.Stream;

import static com.google.common.collect.ImmutableList.toImmutableList;
import static io.spine.server.model.MethodExceptionCheck.check;
import static io.spine.server.model.SignatureMismatch.Severity.ERROR;
import static io.spine.server.model.SignatureMismatch.Severity.WARN;

/**
 * The criteria of {@linkplain Method method} matching to a certain {@linkplain ReceptorSignature
 * set of requirements}, applied to the receptors.
 *
 * <p>Each criterion defines the {@linkplain #severity() severity} of its violation.
 * Depending on it, the callees may refuse to work with the tested methods.
 *
 * <p>Additionally, upon testing the criteria provide a number of {@linkplain SignatureMismatch
 * signature mismatches}, that may later be used for diagnostic purposes.
 */
@Internal
public enum MatchCriterion {

    /**
     * The criterion, which checks that the method declares no type parameters.
     *
     * <p>Receptors are called by the framework, never by the code of users, so type
     * parameters bring nothing to them. Type parameters of the class declaring
     * the method are not checked.
     */
    TYPE_PARAMETERS(ERROR) {
        @Override
        Optional<SignatureMismatch> test(Method method, ReceptorSignature<?, ?> signature) {
            var typeParameters = method.getTypeParameters();
            if (typeParameters.length == 0) {
                return Optional.empty();
            }
            var names = Stream.of(typeParameters)
                    .map(TypeVariable::getName)
                    .collect(toImmutableList());
            return SignatureMismatch.create(this, SignatureTexts.typeParameters(names));
        }
    },

    /**
     * The criterion, which checks that the Kotlin function of the method declares
     * no parameters with default values.
     *
     * <p>The framework passes all the arguments to a receptor, so default values bring
     * nothing to it. With {@code @JvmOverloads}, they also make the compiler generate
     * a method for each overload, annotated as the function is, which would make
     * several receptors of one function.
     */
    DEFAULT_VALUES(ERROR) {
        @Override
        Optional<SignatureMismatch> test(Method method, ReceptorSignature<?, ?> signature) {
            var names = Methods.parametersWithDefaultValues(method);
            if (names.isEmpty()) {
                return Optional.empty();
            }
            return SignatureMismatch.create(this, SignatureTexts.defaultValues(names));
        }
    },

    /**
     * The criterion, which checks that the method return type is among the
     * {@linkplain ReceptorSignature#returnTypes() expected}.
     */
    RETURN_TYPE(ERROR) {
        @Override
        Optional<SignatureMismatch> test(Method method, ReceptorSignature<?, ?> signature) {
            if (signature.returnTypeMatches(method)) {
                return Optional.empty();
            }
            var annotation = signature.annotation().getSimpleName();
            return SignatureMismatch.create(this, SignatureTexts.returnTypeMismatch(annotation));
        }
    },
    /**
     * The criterion for the method parameters to conform to the
     * {@linkplain ReceptorSignature#params() requirements}.
     *
     * @see AllowedParams#findMatching(Method)
     */
    PARAMETERS(ERROR) {
        @Override
        Optional<SignatureMismatch> test(Method method, ReceptorSignature<?, ?> signature) {
            var matching = signature.params().findMatching(method);
            if (matching.isPresent()) {
                return Optional.empty();
            }
            var annotation = signature.annotation().getSimpleName();
            return SignatureMismatch.create(this, SignatureTexts.parametersMismatch(annotation));
        }
    },

    /**
     * The criterion, which ensures that the method access modifier is among the
     * {@linkplain ReceptorSignature#modifier() expected}.
     */
    ACCESS_MODIFIER(WARN) {
        @Override
        Optional<SignatureMismatch> test(Method method, ReceptorSignature<?, ?> signature) {
            var recommended = signature.modifier();
            var hasMatch = recommended.stream().anyMatch(m -> m.test(method));
            if (hasMatch) {
                return Optional.empty();
            }
            return createMismatch(method, signature, recommended);
        }

        private Optional<SignatureMismatch>
        createMismatch(Method method,
                       ReceptorSignature<?, ?> signature,
                       ImmutableSet<AccessModifier> recommended) {
            var annotation = signature.annotation().getSimpleName();
            var current = AccessModifier.fromMethod(method).toString();
            var names = recommended.stream()
                    .map(AccessModifier::toString)
                    .collect(toImmutableList());
            var text = SignatureTexts.accessModifierMismatch(current, names, annotation);
            return SignatureMismatch.create(this, text);
        }
    },

    /**
     * The criterion checking that the tested method throws only
     * {@linkplain ReceptorSignature#allowedThrowable() allowed exceptions}.
     */
    PROHIBITED_EXCEPTION(ERROR) {

        @Override
        Optional<SignatureMismatch> test(Method method, ReceptorSignature<?, ?> signature) {
            @Nullable Class<? extends Throwable> allowed =
                    signature.allowedThrowable().orElse(null);
            var checker = check(method, allowed);
            var prohibited = checker.findProhibited();
            if (prohibited.isEmpty()) {
                return Optional.empty();
            }
            var thrown = prohibited.stream()
                    .map(Classes::sourceName)
                    .collect(toImmutableList());
            var text = allowed == null
                       ? SignatureTexts.prohibitedException(thrown)
                       : SignatureTexts.prohibitedException(thrown, Classes.sourceName(allowed));
            return SignatureMismatch.create(this, text);
        }
    };

    private final SignatureMismatch.Severity severity;

    /**
     * Creates an instance with the given severity of the signature mismatch.
     */
    MatchCriterion(SignatureMismatch.Severity severity) {
        this.severity = severity;
    }

    /**
     * Tests the method against the rules defined by the signature.
     *
     * @param method
     *         the method to test
     * @param signature
     *         the signature to use in testing
     * @return {@link Optional#empty() Optional.empty()} if there was no mismatch,
     *         or the {@code Optional<SignatureMismatch>} of the mismatch detected.
     */
    abstract Optional<SignatureMismatch> test(Method method, ReceptorSignature<?, ?> signature);

    final SignatureMismatch.Severity severity() {
        return severity;
    }
}

