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

package io.spine.server.log.given;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.ImmutableMap;
import io.spine.logging.WithLogging;
import io.spine.server.aggregate.Aggregate;
import io.spine.server.command.Assign;
import io.spine.server.log.Book;
import io.spine.server.log.BookReturned;
import io.spine.server.log.BooksBorrowed;
import io.spine.server.log.BorrowBooks;
import io.spine.server.log.Isbn;
import io.spine.server.log.LibraryCard;
import io.spine.server.log.LibraryCardId;
import io.spine.server.log.ReturnBook;
import io.spine.server.log.UnknownBook;

import java.util.ArrayList;
import java.util.List;

import static io.spine.server.log.given.Books.BIG_BLUE_BOOK;
import static io.spine.server.log.given.Books.BIG_RED_BOOK;
import static io.spine.server.log.given.Books.SMALL_GREEN_BOOK;
import static io.spine.server.log.given.Books.dddDistilled;
import static io.spine.server.log.given.Books.domainDrivenDesign;
import static io.spine.server.log.given.Books.implementingDdd;
import static java.lang.String.format;

public final class CardAggregate
        extends Aggregate<LibraryCardId, LibraryCard, LibraryCard.Builder>
        implements WithLogging {

    private static final ImmutableMap<Isbn, Book> knownBooks = ImmutableMap.of(
            BIG_BLUE_BOOK, domainDrivenDesign(),
            BIG_RED_BOOK, implementingDdd(),
            SMALL_GREEN_BOOK, dddDistilled()
    );

    @Assign
    BooksBorrowed handle(BorrowBooks command) throws UnknownBook {
        var event = BooksBorrowed.newBuilder().setCard(id());
        List<Isbn> unknownBooks = new ArrayList<>();
        for (var bookId : command.getBookIdList()) {
            var book = knownBooks.get(bookId);
            if (book != null) {
                event.addBook(book);
                var authors = book.getAuthorList();
                var firstAuthor = authors.get(0);
                logger().atDebug().log(() -> format(
                        "Adding to order: %s by %s %s",
                            book.getTitle(),
                            firstAuthor.getGivenName(),
                            firstAuthor.getFamilyName()));
            } else {
                logger().atWarning().log(() -> format(
                        "Cannot lend an unknown book. ISBN: `%s`", bookId.getValue()));
                unknownBooks.add(bookId);
            }
        }
        if (!unknownBooks.isEmpty()) {
            throw UnknownBook.newBuilder()
                    .addAllBook(unknownBooks)
                    .build();
        } else {
            var borrowed = event.build();
            builder().addAllBook(borrowed.getBookList());
            return borrowed;
        }
    }

    @Assign
    BookReturned handle(ReturnBook command) throws UnknownBook {
        var isbn = command.getBook();
        var book = knownBooks.get(isbn);
        if (book == null) {
            var rejection = UnknownBook.newBuilder()
                    .addAllBook(ImmutableList.of(isbn))
                    .build();
            logger().atError().withCause(rejection).log(() -> format(
                    "Cannot return an unknown book. ISBN: `%s`", isbn.getValue()));
            throw rejection;
        } else {
            var event = BookReturned.newBuilder()
                    .setCard(id())
                    .setBook(book)
                    .build();
            var list = builder().getBookList();
            var bookIndex = list.indexOf(book);
            builder().removeBook(bookIndex);
            return event;
        }
    }
}
