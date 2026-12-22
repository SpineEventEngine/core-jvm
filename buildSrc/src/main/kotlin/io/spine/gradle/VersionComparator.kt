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

package io.spine.gradle

/**
 * Compares dependency version strings by their meaning rather than lexicographically.
 *
 * Numeric segments are ordered as numbers, so `10.0.0` is newer than `9.2.0`, and
 * `2.0.0-SNAPSHOT.100` is newer than `2.0.0-SNAPSHOT.99`. A plain `String` comparison
 * would order both pairs the other way around.
 *
 * The rules follow Semantic Versioning where it applies:
 *
 *  1. A version consists of a release part and an optional qualifier, separated by
 *     the first `-`: for `2.0.0-SNAPSHOT.100` these are `2.0.0` and `SNAPSHOT.100`.
 *  2. Both parts are compared segment by segment, as split by `.`, and also by `-`
 *     within a qualifier. Qualifier segments are split further at each boundary between
 *     letters and digits: `M10` reads as `M` and `10`. Two numeric segments are compared
 *     as numbers, two textual ones as case-insensitive text, and a numeric segment is
 *     older than a textual one.
 *  3. When one version runs out of segments, it is the older one: `1.0.1` is newer
 *     than `1.0`, and `1.0.0-RC.1` is newer than `1.0.0-RC`.
 *  4. When the release parts are equal, a version without a qualifier is newer than
 *     a version with one: `2.0.0` is newer than `2.0.0-SNAPSHOT.100`.
 *  5. As an exception to the rules 2 and 3, a `SNAPSHOT` segment following another one
 *     is older than anything else in its place, including no segment. So the snapshots
 *     of a pre-release lead to it, as those of a release do: `2.0.0-M2-SNAPSHOT.001`
 *     is newer than `2.0.0-M1`, but older than `2.0.0-M2`. Gradle and Maven order
 *     such versions the same way.
 *
 * Unlike full Maven semantics, qualifiers carry almost no special meaning: `alpha`, `jre`,
 * and a leading `SNAPSHOT` are ordered as plain text. Besides the snapshots of
 * a pre-release, the one exception is the ranking of milestones and release candidates:
 * a release candidate is closer to its release than a milestone, so `2.0.0-RC1` is newer
 * than `2.0.0-M10`.
 *
 * Keeping the rules so few makes the order simple and predictable, both for the
 * reports, where only the relative recency of the versions of the same artifact matters,
 * and for the version-increment check of the milestones and release candidates.
 */
internal object VersionComparator : Comparator<String> {

    override fun compare(left: String, right: String): Int {
        val (leftRelease, leftQualifier) = left.parse()
        val (rightRelease, rightQualifier) = right.parse()
        val byRelease = compareSegments(leftRelease, rightRelease)
        if (byRelease != 0) {
            return byRelease
        }
        return when {
            leftQualifier == null && rightQualifier == null -> 0
            leftQualifier == null -> 1
            rightQualifier == null -> -1
            else -> compareSegments(leftQualifier, rightQualifier)
        }
    }

    /**
     * Splits this version into the segments of its release part and the segments
     * of its qualifier, the latter being `null` when the version has no qualifier.
     */
    private fun String.parse(): Pair<List<String>, List<String>?> {
        val release = substringBefore('-')
        val qualifier = if ('-' in this) substringAfter('-') else null
        return release.split('.') to qualifier
            ?.split('.', '-')
            ?.flatMap { it.split(letterDigitBoundary) }
    }

    private fun compareSegments(left: List<String>, right: List<String>): Int {
        for (index in 0 until maxOf(left.size, right.size)) {
            val leftSegment = left.getOrElse(index) { "" }
            val rightSegment = right.getOrElse(index) { "" }
            val bySegment = if (index == 0) {
                compareSegment(leftSegment, rightSegment)
            } else {
                compareFollowingSegment(leftSegment, rightSegment)
            }
            if (bySegment != 0) {
                return bySegment
            }
        }
        return 0
    }

    /**
     * Compares segments that follow other, equal ones, ordering `SNAPSHOT` below
     * anything else in its place, including an absent segment.
     *
     * Ranking `SNAPSHOT` below an absent segment only would make the order non-transitive:
     * `M2` < `M2-alpha` < `M2-SNAPSHOT` < `M2`.
     */
    private fun compareFollowingSegment(left: String, right: String): Int {
        val leftSnapshot = left.equals(SNAPSHOT, ignoreCase = true)
        val rightSnapshot = right.equals(SNAPSHOT, ignoreCase = true)
        return when {
            leftSnapshot && rightSnapshot -> 0
            leftSnapshot -> -1
            rightSnapshot -> 1
            else -> compareSegment(left, right)
        }
    }

    /**
     * Compares single segments, ordering an absent (empty) segment below any present
     * one, a numeric segment below a textual one, numbers by their value, and text
     * [case-insensitively, with milestones and release candidates ranked][compareText].
     *
     * Keeping the empty, numeric, and textual segments in distinct buckets makes
     * the order transitive: comparing a numeric pair as numbers, but a mixed pair
     * as text, would order `2` < `10` < `1a` < `2`.
     */
    private fun compareSegment(left: String, right: String): Int {
        if (left.isEmpty() || right.isEmpty()) {
            return left.length.compareTo(right.length)
        }
        val leftNumber = left.toLongOrNull()
        val rightNumber = right.toLongOrNull()
        return when {
            leftNumber != null && rightNumber != null -> leftNumber.compareTo(rightNumber)
            leftNumber != null -> -1
            rightNumber != null -> 1
            else -> compareText(left, right)
        }
    }

    /**
     * Compares textual segments as case-insensitive text, except that a release candidate
     * (`RC`) ranks above a milestone (`M`), as [rankedQualifiers] lists them.
     *
     * The explicit rank matches the alphabetical order, so mixing ranked and unranked
     * qualifiers keeps the order transitive. The rank states the intent rather than
     * relying on the alphabet.
     */
    private fun compareText(left: String, right: String): Int {
        val leftRank = rankedQualifiers.indexOfFirst { it.equals(left, ignoreCase = true) }
        val rightRank = rankedQualifiers.indexOfFirst { it.equals(right, ignoreCase = true) }
        if (leftRank >= 0 && rightRank >= 0) {
            return leftRank.compareTo(rightRank)
        }
        return left.compareTo(right, ignoreCase = true)
    }

    /**
     * The qualifier of a snapshot version.
     */
    private const val SNAPSHOT = "SNAPSHOT"

    /**
     * The qualifiers ranked explicitly against each other, from the farthest from
     * the release to the closest: a milestone, then a release candidate.
     *
     * Keep the entries in case-insensitive alphabetical order. A rank that contradicts
     * the alphabet makes the order non-transitive against the unranked qualifiers:
     * ranking `dev` below `alpha` would order `alpha` < `beta` < `dev` < `alpha`.
     */
    private val rankedQualifiers = listOf("M", "RC")

    /**
     * The boundaries between letters and digits, at which a segment splits further.
     */
    private val letterDigitBoundary = Regex("(?<=\\p{L})(?=\\d)|(?<=\\d)(?=\\p{L})")
}
