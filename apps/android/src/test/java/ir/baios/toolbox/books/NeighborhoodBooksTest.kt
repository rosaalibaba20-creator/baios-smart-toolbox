package ir.baios.toolbox.books

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NeighborhoodBooksTest {
    @Test
    fun allDemoBooksHaveTopicLoanDurationConditionsDemoLabelAndNoPhoneNumbers() {
        val books = NeighborhoodBooksDemoCatalog.books
        assertTrue(books.size >= 4)
        val phonePattern = Regex("(09|\\+98|۰۹)[0-9۰-۹\\s-]{7,}")

        books.forEach { book ->
            assertTrue("Book ${book.id} must be demo", book.isDemo)
            assertTrue("Book ${book.id} topic valid", book.topic in NeighborhoodBooksDemoCatalog.topics)
            assertTrue("Book ${book.id} loanDurationLabel must mention نمایشی", book.loanDurationLabel.contains(BOOKS_DEMO_LABEL))
            assertTrue("Book ${book.id} lenderLabel must mention نمایشی", book.lenderLabel.contains(BOOKS_DEMO_LABEL))
            assertTrue("Book ${book.id} conditions must mention نمایشی", book.conditions.contains(BOOKS_DEMO_LABEL))
            val combined = "${book.title} ${book.lenderLabel} ${book.conditions}"
            assertFalse("Book ${book.id} must not contain phone numbers", phonePattern.containsMatchIn(combined))
        }
        val ids = books.map { it.id }
        assertEquals("Book IDs must be unique", ids.size, ids.toSet().size)
        assertTrue(books.any { it.isAvailable })
        assertTrue(books.any { !it.isAvailable })
    }

    @Test
    fun filterBooksByTopicFavoritesAndRequestsWorks() {
        val all = NeighborhoodBooksDemoCatalog.books
        assertEquals(all.size, NeighborhoodBooksOps.filterBooks(all).size)

        val stories = NeighborhoodBooksOps.filterBooks(all, selectedTopic = "داستان و رمان")
        assertTrue(stories.isNotEmpty())
        assertTrue(stories.all { it.topic == "داستان و رمان" })

        val favs = NeighborhoodBooksOps.filterBooks(
            books = all,
            favoritesOnly = true,
            favoriteIds = setOf("bk-everyday-science", "bk-local-history")
        )
        assertEquals(setOf("bk-everyday-science", "bk-local-history"), favs.map { it.id }.toSet())

        val reqs = NeighborhoodBooksOps.filterBooks(
            books = all,
            requestsOnly = true,
            requestedIds = setOf("bk-habits-guide")
        )
        assertEquals(listOf("bk-habits-guide"), reqs.map { it.id })
    }

    @Test
    fun borrowRequestRespectsAvailabilityDuplicatesAndCancel() {
        val (_, unknownReq) = NeighborhoodBooksOps.requestBorrow(emptySet(), "unknown-book")
        assertFalse(unknownReq)

        // Unavailable book cannot be borrowed
        val (_, unavailableReq) = NeighborhoodBooksOps.requestBorrow(emptySet(), "bk-kids-fables")
        assertFalse(unavailableReq)

        val (reqs, added) = NeighborhoodBooksOps.requestBorrow(emptySet(), "bk-persian-short-stories")
        assertTrue(added)
        assertFalse(NeighborhoodBooksOps.requestBorrow(reqs, "bk-persian-short-stories").second)
        assertEquals(reqs, NeighborhoodBooksOps.decodeIds(NeighborhoodBooksOps.encodeIds(reqs)))

        val (afterCancel, removed) = NeighborhoodBooksOps.cancelBorrow(reqs, "bk-persian-short-stories")
        assertTrue(removed)
        assertTrue(afterCancel.isEmpty())
        assertFalse(NeighborhoodBooksOps.cancelBorrow(afterCancel, "bk-persian-short-stories").second)
    }

    @Test
    fun favoritesAndAvailabilityLabelWorkCleanly() {
        val (_, unknownFav) = NeighborhoodBooksOps.addFavorite(emptySet(), "unknown-book")
        assertFalse(unknownFav)

        // Unavailable book can still be saved to favorites
        val (favs, added) = NeighborhoodBooksOps.addFavorite(emptySet(), "bk-kids-fables")
        assertTrue(added)
        assertFalse(NeighborhoodBooksOps.addFavorite(favs, "bk-kids-fables").second)
        assertEquals(favs, NeighborhoodBooksOps.decodeIds(NeighborhoodBooksOps.encodeIds(favs)))
        val (afterRemove, removed) = NeighborhoodBooksOps.removeFavorite(favs, "bk-kids-fables")
        assertTrue(removed)
        assertTrue(afterRemove.isEmpty())

        val availableBook = NeighborhoodBooksDemoCatalog.bookById("bk-persian-short-stories")!!
        assertEquals("آماده امانت (نمایشی)", NeighborhoodBooksOps.availabilityLabel(availableBook, isRequested = false))
        assertEquals("درخواست امانت روی گوشی ثبت شد (نمایشی)", NeighborhoodBooksOps.availabilityLabel(availableBook, isRequested = true))
        val unavailableBook = NeighborhoodBooksDemoCatalog.bookById("bk-kids-fables")!!
        assertEquals("در حال امانت (نمایشی)", NeighborhoodBooksOps.availabilityLabel(unavailableBook, isRequested = false))
    }
}
