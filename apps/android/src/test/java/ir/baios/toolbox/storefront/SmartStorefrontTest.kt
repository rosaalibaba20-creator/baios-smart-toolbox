package ir.baios.toolbox.storefront

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartStorefrontTest {

    @Test
    fun parsesSampleColloquialShoeSpeech() {
        val speech = "کفش مردانه مشکی، سایز ۴۱ تا ۴۴، یک میلیون و دویست هزار تومان، سه جفت موجوده"
        val draft = SmartStorefrontParser.buildDraft(
            id = "sf-1",
            rawSpeech = speech,
            photoAnalysis = null,
            photoPath = null,
            entryMode = StorefrontEntryMode.SPEECH,
            existingProducts = emptyList(),
            nowMillis = 1000L
        )
        assertTrue(draft.name.contains("کفش مردانه"))
        assertEquals("مشکی", draft.color)
        assertEquals("۴۱ تا ۴۴", draft.size)
        assertEquals(1_200_000L, draft.priceToman)
        assertEquals(3, draft.stock)
        assertEquals("کفش و کتانی", draft.category)
        assertEquals(FieldSource.SPEECH, draft.fieldSources[StorefrontField.PRICE])
        assertEquals(FieldSource.SPEECH, draft.fieldSources[StorefrontField.STOCK])
        assertEquals(FieldSource.APP_SUGGESTION, draft.fieldSources[StorefrontField.CATEGORY])
        // Brand was NOT mentioned, so it must NEVER be invented and must stay uncertain.
        assertEquals("", draft.brand)
        assertTrue(StorefrontField.BRAND in draft.uncertainFields)
        assertTrue(draft.isDemo)
    }

    @Test
    fun unknownPriceIsNeverInventedAndMarkedUncertain() {
        val speech = "کیف چرمی قهوه‌ای، دو عدد موجوده"
        val draft = SmartStorefrontParser.buildDraft(
            id = "sf-2",
            rawSpeech = speech,
            photoAnalysis = null,
            photoPath = null,
            entryMode = StorefrontEntryMode.SPEECH,
            existingProducts = emptyList(),
            nowMillis = 2000L
        )
        assertNull(draft.priceToman)
        assertTrue(StorefrontField.PRICE in draft.uncertainFields)
        assertEquals(StorefrontStatus.NEEDS_REVIEW, draft.status)
        assertEquals(2, draft.stock)
    }

    @Test
    fun convertsTomanAndRialWithPersianAndEnglishDigits() {
        assertEquals(1_200_000L, SmartStorefrontParser.extractPriceToman("قیمت ۱٬۲۰۰٬۰۰۰ تومان"))
        assertEquals(1_200_000L, SmartStorefrontParser.extractPriceToman("1,200,000 تومان"))
        assertEquals(1_200_000L, SmartStorefrontParser.extractPriceToman("۱۲٬۰۰۰٬۰۰۰ ریال"))
        assertEquals(1_200_000L, SmartStorefrontParser.extractPriceToman("12000000 ریال"))
        assertEquals(1_200_000L, SmartStorefrontParser.extractPriceToman("دوازده میلیون ریال"))
        assertEquals(850_000L, SmartStorefrontParser.extractPriceToman("هشتصد و پنجاه هزار تومن"))
    }

    @Test
    fun detectsAndResolvesPhotoVsSpeechConflict() {
        val photo = PhotoAnalysisResult(800, 600, "قرمز", "عکس محلی")
        val draft = SmartStorefrontParser.buildDraft(
            id = "sf-3",
            rawSpeech = "کفش اسپرت مشکی، سایز 42، 900000 تومان، 4 جفت موجوده",
            photoAnalysis = photo,
            photoPath = "/local/fake.jpg",
            entryMode = StorefrontEntryMode.PHOTO_AND_SPEECH,
            existingProducts = emptyList(),
            nowMillis = 3000L
        )
        assertTrue(draft.hasUnresolvedConflicts)
        assertEquals(1, draft.conflicts.size)
        assertEquals("قرمز", draft.conflicts[0].photoValue)
        assertEquals("مشکی", draft.conflicts[0].speechValue)
        assertEquals(StorefrontStatus.NEEDS_REVIEW, draft.status)

        // Cannot publish while conflict is unresolved
        val blocked = SmartStorefrontOps.publish(draft, sellerTouchConfirmed = true)
        assertFalse(blocked.success)

        // Resolve conflict in favor of photo
        val resolved = SmartStorefrontOps.resolveConflict(
            draft, StorefrontField.COLOR, "قرمز", FieldSource.PHOTO
        )
        assertFalse(resolved.hasUnresolvedConflicts)
        assertEquals("قرمز", resolved.color)
        assertEquals(FieldSource.PHOTO, resolved.fieldSources[StorefrontField.COLOR])

        val ok = SmartStorefrontOps.publish(resolved, sellerTouchConfirmed = true)
        assertTrue(ok.success)
        assertEquals(StorefrontStatus.PUBLISHED, ok.product.status)
    }

    @Test
    fun warnsOnPossibleDuplicateProduct() {
        val existing = SmartStorefrontParser.buildDraft(
            id = "sf-10",
            rawSpeech = "کفش مردانه مشکی، سایز ۴۲، یک میلیون تومان، ۲ جفت موجوده",
            photoAnalysis = null,
            photoPath = null,
            entryMode = StorefrontEntryMode.SPEECH,
            existingProducts = emptyList(),
            nowMillis = 100L
        )
        val duplicate = SmartStorefrontParser.buildDraft(
            id = "sf-11",
            rawSpeech = "کفش مردانه مشکی، سایز ۴۳، یک میلیون و صد هزار تومان، ۱ جفت موجوده",
            photoAnalysis = null,
            photoPath = null,
            entryMode = StorefrontEntryMode.SPEECH,
            existingProducts = listOf(existing),
            nowMillis = 200L
        )
        assertEquals("sf-10", duplicate.duplicateOfId)
        assertNotNull(duplicate.duplicateWarningFa)
        assertEquals(StorefrontStatus.NEEDS_REVIEW, duplicate.status)
    }

    @Test
    fun publishingWithoutTouchConfirmationIsBlocked() {
        val draft = SmartStorefrontParser.buildDraft(
            id = "sf-20",
            rawSpeech = "کفش مردانه مشکی، سایز ۴۱ تا ۴۴، یک میلیون و دویست هزار تومان، سه جفت موجوده",
            photoAnalysis = null,
            photoPath = null,
            entryMode = StorefrontEntryMode.SPEECH,
            existingProducts = emptyList()
        )
        val refused = SmartStorefrontOps.publish(draft, sellerTouchConfirmed = false)
        assertFalse(refused.success)
        assertFalse(refused.product.sellerApproved)
        assertFalse(refused.product.status == StorefrontStatus.PUBLISHED)

        val accepted = SmartStorefrontOps.publish(draft, sellerTouchConfirmed = true)
        assertTrue(accepted.success)
        assertTrue(accepted.product.sellerApproved)
        assertEquals(StorefrontStatus.PUBLISHED, accepted.product.status)
    }

    @Test
    fun draftPersistenceRoundTripsAndPreviewShowsOnlyPublished() {
        val draftOnly = SmartStorefrontParser.buildDraft(
            id = "sf-30",
            rawSpeech = "پیراهن سفید، سایز لارج، ۵۰۰ هزار تومان، ناموجود",
            photoAnalysis = null,
            photoPath = null,
            entryMode = StorefrontEntryMode.SPEECH,
            existingProducts = emptyList(),
            nowMillis = 5000L
        )
        val published = SmartStorefrontOps.publish(
            SmartStorefrontParser.buildDraft(
                id = "sf-31",
                rawSpeech = "کتانی آبی، سایز ۴۰، ۹۰۰ هزار تومان، ۴ جفت موجوده",
                photoAnalysis = null,
                photoPath = null,
                entryMode = StorefrontEntryMode.SPEECH,
                existingProducts = emptyList(),
                nowMillis = 6000L
            ),
            sellerTouchConfirmed = true
        ).product

        val json = SmartStorefrontOps.encodeProducts(listOf(draftOnly, published))
        val restored = SmartStorefrontOps.decodeProducts(json)
        assertEquals(2, restored.size)
        assertEquals(draftOnly.name, restored[0].name)
        assertEquals(0, restored[0].stock)
        assertTrue(restored[0].isOutOfStock)

        val preview = SmartStorefrontOps.filterProducts(restored, query = "", publishedOnly = true)
        assertEquals(1, preview.size)
        assertEquals("sf-31", preview[0].id)

        val summary = SmartStorefrontOps.summarize(restored)
        assertEquals(2, summary.total)
        assertEquals(1, summary.published)
        assertEquals(1, summary.outOfStock)
    }

    @Test
    fun q28v2ThirtyProductsFiveTradesBatchAndCustomerOnlyApproved() {
        val trades = listOf("کفش مردانه مشکی", "پیراهن سفید", "کیف چرمی قهوه‌ای", "ساعت مچی نقره‌ای", "عینک آفتابی مشکی")
        val raw = (1..30).joinToString("\n") { i ->
            "${trades[i % 5]} شماره $i، ${(100 + i)} هزار تومان، ${i % 4} عدد موجوده"
        }
        val batch = SmartStorefrontOps.batchImport(raw, emptyList(), "sf-batch")
        assertEquals(30, batch.size)
        // هیچ‌کدام بدون تأیید فروشنده در نمای مشتری نیستند.
        assertTrue(SmartStorefrontOps.customerItems(batch).isEmpty())
        val approved = batch.mapIndexed { idx, p ->
            if (idx % 3 == 0) SmartStorefrontOps.publish(p, sellerTouchConfirmed = true).product else p
        }
        val customer = SmartStorefrontOps.customerItems(approved)
        assertEquals(10, customer.size)
        assertTrue(customer.all { it.priceConfirmedAtMillis != null })
        assertTrue(SmartStorefrontOps.categories(approved).isNotEmpty())
    }

    @Test
    fun q28v2StatusesOutOfStockIncompleteAndRestock() {
        val unclear = SmartStorefrontParser.buildDraft(
            id = "sf-u", rawSpeech = "یه چیزی نامفهوم", photoAnalysis = null, photoPath = null,
            entryMode = StorefrontEntryMode.SPEECH, existingProducts = emptyList(), nowMillis = 1L
        )
        assertNull(unclear.priceToman)
        assertEquals(StorefrontStatus.INCOMPLETE, unclear.effectiveStatus)
        val pub = SmartStorefrontOps.publish(
            SmartStorefrontParser.buildDraft(
                id = "sf-o", rawSpeech = "کتانی آبی، ۹۰۰ هزار تومان، ناموجود",
                photoAnalysis = null, photoPath = null,
                entryMode = StorefrontEntryMode.SPEECH, existingProducts = emptyList(), nowMillis = 2L
            ), sellerTouchConfirmed = true
        ).product
        assertEquals(StorefrontStatus.OUT_OF_STOCK, pub.effectiveStatus)
        assertEquals("ناموجود", pub.toCustomerItem()?.stockLabelFa)
        assertEquals(StorefrontStatus.PUBLISHED, SmartStorefrontOps.restock(pub, 5).status)
    }

    @Test
    fun q28v2DuplicatePhotoOfflineRecoveryAndPhotoDeletion() {
        val p = SmartStorefrontParser.buildDraft(
            id = "sf-p", rawSpeech = "کیف مشکی، ۷۰۰ هزار تومان، ۲ عدد موجوده",
            photoAnalysis = null, photoPath = "/local/photo1.jpg",
            entryMode = StorefrontEntryMode.PHOTO_AND_SPEECH, existingProducts = emptyList(), nowMillis = 3L
        )
        assertNotNull(SmartStorefrontOps.findSamePhoto("/local/photo1.jpg", listOf(p), exceptId = "other"))
        // آفلاین/بازیابی: رفت‌وبرگشت ذخیره محلی بدون شبکه، و حذف عکس محصول را خراب نمی‌کند.
        val noPhoto = p.copy(photoPath = null)
        val restored = SmartStorefrontOps.decodeProducts(SmartStorefrontOps.encodeProducts(listOf(noPhoto)))
        assertEquals(1, restored.size)
        assertNull(restored[0].photoPath)
        assertEquals(700_000L, restored[0].priceToman)
    }
}
