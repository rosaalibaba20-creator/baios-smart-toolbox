package ir.baios.toolbox.reviews

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShopReviewsTest {
    @Test
    fun allDemoShopsHaveRatingsCountsSampleReviewsRepliesAndDemoLabel() {
        assertTrue(ReviewsDemoCatalog.shops.isNotEmpty())
        ReviewsDemoCatalog.shops.forEach { shop ->
            assertTrue("Shop ${shop.id} must be demo", shop.isDemo)
            assertTrue("Shop ${shop.id} must have multiple sample reviews", shop.sampleReviews.size >= 2)
            val avg = ShopReviewsOps.averageStars(shop, emptyList())
            assertTrue("Average rating for ${shop.id} must be 1..5", avg in 1.0..5.0)
            assertEquals(shop.sampleReviews.size, ShopReviewsOps.reviewCount(shop, emptyList()))
            shop.sampleReviews.forEach { review ->
                assertTrue("Sample review must be marked demo", review.isDemo)
                assertTrue("Sample review must include a shop reply", !review.shopReply.isNullOrBlank())
                assertTrue("Sample review comment must mention نمایشی", review.comment.contains(REVIEWS_DEMO_LABEL))
            }
        }
    }

    @Test
    fun antiFakePolicyAndCriticalReviewPreservationArePresent() {
        assertTrue(ANTI_FAKE_POLICY_TEXT.contains("ممنوع"))
        assertTrue(ANTI_FAKE_POLICY_TEXT.contains("خرید ستاره"))
        assertTrue(ANTI_FAKE_POLICY_TEXT.contains("حذف نمی‌شود"))
        val allSampleReviews = ReviewsDemoCatalog.shops.flatMap { it.sampleReviews }
        assertTrue(
            "Catalog should demonstrate at least one critical review that remains visible",
            allSampleReviews.any { it.stars <= 2 && !it.shopReply.isNullOrBlank() }
        )
    }

    @Test
    fun localReviewSubmissionUpdatesCountAndAverageAndRejectsInvalidInput() {
        val shop = ReviewsDemoCatalog.shops.first()
        val initialCount = ShopReviewsOps.reviewCount(shop, emptyList())

        val (badStarList, badStarAdded) = ShopReviewsOps.addUserReview(emptyList(), shop.id, 6, "متن نمونه")
        assertFalse(badStarAdded)
        assertTrue(badStarList.isEmpty())

        val (emptyList, emptyAdded) = ShopReviewsOps.addUserReview(emptyList(), shop.id, 4, "   ")
        assertFalse(emptyAdded)
        assertTrue(emptyList.isEmpty())

        val (unknownList, unknownAdded) = ShopReviewsOps.addUserReview(emptyList(), "unknown-shop", 5, "متن")
        assertFalse(unknownAdded)
        assertTrue(unknownList.isEmpty())

        val (updated, added) = ShopReviewsOps.addUserReview(emptyList(), shop.id, 1, "نظر انتقادی واقعی آزمایشی")
        assertTrue(added)
        assertEquals(initialCount + 1, ShopReviewsOps.reviewCount(shop, updated))
        assertTrue(ShopReviewsOps.combinedReviews(shop, updated).any { it.comment.contains("انتقادی") })
    }

    @Test
    fun userReviewsCodecRoundTripsWithoutLoss() {
        val shop = ReviewsDemoCatalog.shops.first()
        val (reviews, added) = ShopReviewsOps.addUserReview(emptyList(), shop.id, 3, "کیفیت متوسط نمایشی")
        assertTrue(added)
        val encoded = ShopReviewsOps.encodeUserReviews(reviews)
        val decoded = ShopReviewsOps.decodeUserReviews(encoded)
        assertEquals(1, decoded.size)
        assertEquals(shop.id, decoded.first().shopId)
        assertEquals(3, decoded.first().stars)
        assertEquals("کیفیت متوسط نمایشی", decoded.first().comment)
        assertTrue(decoded.first().isUserSubmitted)
        assertFalse(decoded.first().shopReply.isNullOrBlank())
    }
}
