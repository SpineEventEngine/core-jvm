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

import com.google.common.collect.ImmutableList;
import io.spine.annotation.Internal;
import io.spine.annotation.VisibleForTesting;

import java.lang.reflect.Method;
import java.util.Optional;

import static com.google.common.base.Preconditions.checkNotNull;
import static com.google.common.collect.ImmutableList.toImmutableList;

/**
 * The mismatch of a signature.
 */
@Internal
public final class SignatureMismatch {

    /**
     * The criterion, whose requirements were not met.
     */
    private final MatchCriterion unmetCriterion;

    /**
     * The severity of the mismatch.
     *
     * <p>Users of this class should consider building their handling logic depending
     * on the value of this field. E.g. {@link Severity#ERROR ERROR} severity should probably
     * be handled by raising an exception, such as {@link SignatureMismatchException}.
     */
    private final Severity severity;

    /**
     * The message telling what the mismatch is.
     */
    private final String message;

    private SignatureMismatch(MatchCriterion criterion, String message) {
        this.unmetCriterion = criterion;
        this.severity = criterion.severity();
        this.message = message;
    }

    static String formatMsg(Method method, Iterable<SignatureMismatch> mismatches) {
        var list = ImmutableList.copyOf(mismatches);
        var errors = textsOf(list, true);
        var warnings = textsOf(list, false);
        return SignatureTexts.signatureMismatch(Methods.reference(method), errors, warnings);
    }

    private static ImmutableList<String>
    textsOf(ImmutableList<SignatureMismatch> mismatches, boolean errors) {
        return mismatches.stream()
                .filter(mismatch -> mismatch.isError() == errors)
                .map(SignatureMismatch::toString)
                .collect(toImmutableList());
    }

    /** Returns whether this mismatch is of {@code ERROR} severity. */
    boolean isError() {
        return severity == Severity.ERROR;
    }

    /** Returns whether this mismatch is of {@code WARN} severity. */
    boolean isWarning() {
        return severity == Severity.WARN;
    }

    /**
     * Returns the match criterion, whose requirements were violated.
     */
    @VisibleForTesting
    public MatchCriterion getUnmetCriterion() {
        return unmetCriterion;
    }

    /**
     * Creates a new mismatch of the criterion.
     *
     * @param criterion
     *         the criterion
     * @param message
     *         the text telling what the mismatch is
     * @return a new {@code SignatureMismatch} instance wrapped in {@code Optional}
     *         that is guaranteed to be non-empty
     */
    static Optional<SignatureMismatch> create(MatchCriterion criterion, String message) {
        checkNotNull(criterion);
        checkNotNull(message);
        var result = new SignatureMismatch(criterion, message);
        return Optional.of(result);
    }

    /**
     * The severity level of the mismatch.
     */
    enum Severity {
        /**
         * The mismatch of {@code ERROR} level means that the violation is a show-stopper.
         */
        ERROR,

        /**
         * The mismatch of {@code WARN} level means that the recommended criterion was not met,
         * however, the application execution may proceed.
         */
        WARN
    }

    @Override
    public String toString() {
        return message;
    }
}
