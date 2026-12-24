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

package io.spine.server.storage.memory;

import com.google.protobuf.Message;
import com.google.protobuf.Timestamp;
import com.google.protobuf.util.Timestamps;
import io.spine.query.Direction;
import io.spine.query.RecordColumn;
import io.spine.query.SortBy;
import io.spine.server.storage.RecordWithColumns;

import java.io.Serial;
import java.io.Serializable;
import java.util.Comparator;
import java.util.List;

import static com.google.common.base.Preconditions.checkArgument;
import static com.google.common.base.Preconditions.checkNotNull;
import static io.spine.util.Exceptions.newIllegalStateException;

/**
 * A comparator for sorting the contents of {@link TenantRecords}
 * in a provided {@linkplain SortBy sorting order}.
 *
 * @param <I>
 *         the type of record identifiers
 * @param <R>
 *         the type of records
 * @implNote More sophisticated storage implementations can sort records by
 *         non-{@link Comparable} fields like {@link com.google.protobuf.Message message}-type
 *         fields, depending on their storage method (e.g. comparing the string content of
 *         messages). The in-memory implementation stores all column values "as-is" and cannot do
 *         that. Trying to {@linkplain SortBy sort by} a column of non-comparable type will lead to
 *         an exception being thrown.
 */
public class RecordComparator<I, R extends Message>
        implements Comparator<RecordWithColumns<I, R>>, Serializable {

    @Serial
    private static final long serialVersionUID = 0L;

    private final RecordColumn<R, ?> column;

    private RecordComparator(RecordColumn<R, ?> column) {
        this.column = column;
    }

    /**
     * A static factory for {@code EntityRecordComparator} instances, which sort the
     * {@link TenantRecords} contents in the specified list.
     *
     * @param sortByList
     *         a specification of columns and the directions for sorting
     * @return a new comparator instance, which uses the specified columns and aligns items
     *         in the provided directions
     * @throws IllegalArgumentException
     *         if the provided {@code SortBy} list is empty
     */
    static <I, R extends Message>
    Comparator<RecordWithColumns<I, R>> accordingTo(List<SortBy<?, R>> sortByList) {
        checkArgument(!sortByList.isEmpty(),
                      "`RecordComparator` requires at least one `SortBy` instance.");
        Comparator<RecordWithColumns<I, R>> result = null;
        for (var sortBy : sortByList) {
            Comparator<RecordWithColumns<I, R>> thisComparator;
            var direction = sortBy.direction();
            var column = sortBy.column();
            thisComparator = direction == Direction.ASC
                             ? ascending(column)
                             : descending(column);
            result = result == null
                     ? thisComparator
                     : result.thenComparing(thisComparator);

        }
        return result;
    }

    private static <I, R extends Message>
    Comparator<RecordWithColumns<I, R>> ascending(RecordColumn<R, ?> column) {
        return new RecordComparator<>(column);
    }

    private static <I, R extends Message>
    Comparator<RecordWithColumns<I, R>> descending(RecordColumn<R, ?> column) {
        return RecordComparator.<I, R>ascending(column).reversed();
    }

    @SuppressWarnings({
            "ChainOfInstanceofChecks" /* Different special cases are covered. */,
            "PatternMatchingInstanceof" /* Would not provide better readability here.*/
    })
    @Override
    public int compare(RecordWithColumns<I, R> a, RecordWithColumns<I, R> b) {
        checkNotNull(a);
        checkNotNull(b);

        var columnName = column.name();
        var aValue = a.columnValue(columnName);
        var bValue = b.columnValue(columnName);
        if (aValue == null) {
            return bValue == null ? 0 : -1;
        }
        if (bValue == null) {
            return +1;
        }
        if (aValue instanceof Comparable) {
            @SuppressWarnings({"unchecked", "rawtypes"}) // For convenience.
            var result = ((Comparable) aValue).compareTo(bValue);
            return result;
        }

        if (aValue instanceof Timestamp) {
            var result = Timestamps.compare((Timestamp) aValue, (Timestamp) bValue);
            return result;
        }
        throw newIllegalStateException(
                "The message record value is neither a `Comparable` nor a `Timestamp`."
        );
    }
}
