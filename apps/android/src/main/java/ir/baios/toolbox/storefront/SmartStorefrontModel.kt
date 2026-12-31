package ir.baios.toolbox.storefront

import android.content.Context
import java.io.File
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

const val STOREFRONT_DEMO_LABEL = "نمایشی"
const val STOREFRONT_NEEDS_CONFIRM_LABEL = "نیازمند تأیید"
private const val PREFS_NAME = "baios_smart_storefront_business"
private const val KEY_PRODUCTS = "products_json"
private const val KEY_NEXT_ID = "next_id"

enum class StorefrontStatus(val titleFa: String) {
    DRAFT("پیش‌نویس"),
    NEEDS_REVIEW("نیازمند بررسی"),
    APPROVED("تأییدشده"),
    PUBLISHED("منتشرشده"),
    INCOMPLETE("ناقص"),
    OUT_OF_STOCK("ناموجود"),
    ARCHIVED("بایگانی")
}

enum class FieldSource(val titleFa: String) {
    PHOTO("عکس"),
    SPEECH("گفتار"),
    APP_SUGGESTION("پیشنهاد برنامه"),
    SELLER_INPUT("ورود فروشنده")
}

enum class StorefrontEntryMode(val titleFa: String) {
    PHOTO("عکس"),
    SPEECH("گفتار فارسی"),
    PHOTO_AND_SPEECH("عکس و گفتار"),
    MULTI("چند محصول")
}

data class FieldConflict(
    val fieldKey: String,
    val fieldLabelFa: String,
    val photoValue: String,
    val speechValue: String,
    val resolved: Boolean = false
)

data class StorefrontProduct(
    val id: String,
    val name: String,
    val brand: String,
    val category: String,
    val color: String,
    val size: String,
    val priceToman: Long?,
    val stock: Int?,
    val description: String,
    val tags: List<String>,
    val fieldSources: Map<String, FieldSource>,
    val uncertainFields: Set<String>,
    val conflicts: List<FieldConflict>,
    val duplicateOfId: String? = null,
    val duplicateWarningFa: String? = null,
    val photoPath: String? = null,
    val entryMode: StorefrontEntryMode = StorefrontEntryMode.SPEECH,
    val rawSpeech: String = "",
    val status: StorefrontStatus = StorefrontStatus.DRAFT,
    val sellerApproved: Boolean = false,
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val isDemo: Boolean = true,
    val priceConfirmedAtMillis: Long? = null
) {
    val isOutOfStock: Boolean get() = stock != null && stock == 0
    val hasUnresolvedConflicts: Boolean get() = conflicts.any { !it.resolved }
    val needsCompletion: Boolean
        get() = status == StorefrontStatus.NEEDS_REVIEW ||
            status == StorefrontStatus.INCOMPLETE ||
            uncertainFields.isNotEmpty() ||
            hasUnresolvedConflicts ||
            priceToman == null ||
            stock == null

    /** وضعیت نمایشی یکپارچه مأموریت Q28-V2: پیش‌نویس، ناقص، تأییدشده، ناموجود، بایگانی. */
    val effectiveStatus: StorefrontStatus
        get() = when {
            status == StorefrontStatus.ARCHIVED -> StorefrontStatus.ARCHIVED
            isOutOfStock && sellerApproved -> StorefrontStatus.OUT_OF_STOCK
            needsCompletion && !sellerApproved -> StorefrontStatus.INCOMPLETE
            else -> status
        }

    /** فقط محصول تأییدشده فروشنده در نمای مشتری دیده می‌شود. */
    val isCustomerVisible: Boolean
        get() = sellerApproved && status in setOf(
            StorefrontStatus.APPROVED, StorefrontStatus.PUBLISHED, StorefrontStatus.OUT_OF_STOCK
        ) && name.isNotBlank() && (priceToman ?: 0L) > 0L && !hasUnresolvedConflicts
}

/** نمای امن مشتری: بدون داده داخلی، بهای خرید، گفتار خام و منبع فیلدها. */
data class CustomerStorefrontItem(
    val id: String, val name: String, val brand: String, val category: String,
    val color: String, val size: String, val priceToman: Long,
    val stockLabelFa: String, val description: String, val photoPath: String?,
    val priceConfirmedAtMillis: Long?
)

fun StorefrontProduct.toCustomerItem(): CustomerStorefrontItem? {
    if (!isCustomerVisible) return null
    val price = priceToman ?: return null
    return CustomerStorefrontItem(
        id = id, name = name, brand = brand, category = category, color = color,
        size = size, priceToman = price,
        stockLabelFa = if (isOutOfStock) "ناموجود" else "موجود",
        description = description, photoPath = photoPath,
        priceConfirmedAtMillis = priceConfirmedAtMillis
    )
}

data class StorefrontSummary(
    val total: Int,
    val published: Int,
    val drafts: Int,
    val needsCompletion: Int,
    val outOfStock: Int,
    val archived: Int
)

data class PhotoAnalysisResult(
    val width: Int,
    val height: Int,
    val detectedColor: String?,
    val summaryFa: String
)

data class PublishOutcome(
    val success: Boolean,
    val product: StorefrontProduct,
    val messageFa: String
)

/** Field keys tracked for source provenance and uncertainty. */
object StorefrontField {
    const val NAME = "name"
    const val BRAND = "brand"
    const val CATEGORY = "category"
    const val COLOR = "color"
    const val SIZE = "size"
    const val PRICE = "price"
    const val STOCK = "stock"
    const val DESCRIPTION = "description"
    const val TAGS = "tags"

    val all: List<Pair<String, String>> = listOf(
        NAME to "نام محصول",
        BRAND to "برند",
        CATEGORY to "دسته‌بندی",
        COLOR to "رنگ",
        SIZE to "اندازه / سایز",
        PRICE to "قیمت (تومان)",
        STOCK to "موجودی",
        DESCRIPTION to "توضیح",
        TAGS to "برچسب‌ها"
    )
}

object SmartStorefrontParser {
    private val colorKeywords = listOf(
        "مشکی" to listOf("مشکی", "سیاه"),
        "سفید" to listOf("سفید"),
        "قرمز" to listOf("قرمز", "زرشکی"),
        "آبی" to listOf("آبی", "فیروزه ای"),
        "سرمه‌ای" to listOf("سرمه ای", "سرمه‌ای"),
        "سبز" to listOf("سبز", "زیتونی"),
        "زرد" to listOf("زرد"),
        "نارنجی" to listOf("نارنجی"),
        "قهوه‌ای" to listOf("قهوه ای", "قهوه‌ای", "عسلی", "شکاری"),
        "طوسی" to listOf("طوسی", "خاکستری", "نوک مدادی"),
        "صورتی" to listOf("صورتی", "گلبهی"),
        "بنفش" to listOf("بنفش", "یاسی"),
        "کرم" to listOf("کرم", "بژ"),
        "طلایی" to listOf("طلایی"),
        "نقره‌ای" to listOf("نقره ای", "نقره‌ای")
    )

    private val categoryRules: List<Pair<String, List<String>>> = listOf(
        "کفش و کتانی" to listOf("کفش", "کتانی", "کتونی", "صندل", "بوت", "نیم بوت", "دمپایی"),
        "پوشاک" to listOf("پیراهن", "شلوار", "مانتو", "تی شرت", "تیشرت", "کاپشن", "لباس", "شال", "روسری", "کت", "پلیور"),
        "کیف و اکسسوری" to listOf("کیف", "کوله", "کمربند", "عینک", "ساعت", "دستبند", "گردنبند"),
        "آرایشی و بهداشتی" to listOf("کرم", "عطر", "ادکلن", "شامپو", "رژ", "ضدآفتاب", "آرایشی", "بهداشتی"),
        "لوازم خانه" to listOf("لیوان", "قابلمه", "فرش", "پتو", "بالش", "چراغ", "گلدان", "ظرف", "سرویس"),
        "موبایل و دیجیتال" to listOf("موبایل", "گوشی", "شارژر", "کابل", "هدفون", "ایرپاد", "قاب", "پاوربانک", "لپ تاپ"),
        "ابزار و فنی" to listOf("دریل", "آچار", "پیچ گوشتی", "ابزار", "لامپ", "سیم"),
        "خوراک و نوشیدنی" to listOf("قهوه", "چای", "عسل", "شیرینی", "نان", "روغن", "برنج", "زعفران")
    )

    private val unitsMap = mapOf(
        "صفر" to 0L,
        "یک" to 1L, "یه" to 1L,
        "دو" to 2L,
        "سه" to 3L,
        "چهار" to 4L,
        "پنج" to 5L,
        "شش" to 6L, "شیش" to 6L,
        "هفت" to 7L,
        "هشت" to 8L,
        "نه" to 9L,
        "ده" to 10L,
        "یازده" to 11L,
        "دوازده" to 12L,
        "سیزده" to 13L,
        "چهارده" to 14L,
        "پانزده" to 15L, "پونزده" to 15L,
        "شانزده" to 16L, "شونزده" to 16L,
        "هفده" to 17L,
        "هجده" to 18L,
        "نوزده" to 19L,
        "بیست" to 20L,
        "سی" to 30L,
        "چهل" to 40L,
        "پنجاه" to 50L,
        "شصت" to 60L,
        "هفتاد" to 70L,
        "هشتاد" to 80L,
        "نود" to 90L
    )

    private val hundredsMap = mapOf(
        "صد" to 100L, "یکصد" to 100L,
        "دویست" to 200L,
        "سیصد" to 300L,
        "چهارصد" to 400L,
        "پانصد" to 500L, "پونصد" to 500L,
        "ششصد" to 600L, "شیشصد" to 600L,
        "هفتصد" to 700L,
        "هشتصد" to 800L,
        "نهصد" to 900L
    )

    private val scalesMap = mapOf(
        "هزار" to 1_000L,
        "میلیون" to 1_000_000L,
        "میلیارد" to 1_000_000_000L
    )

    fun toAsciiDigits(raw: String): String = raw.map { ch ->
        when (ch) {
            in '۰'..'۹' -> '0' + (ch - '۰')
            in '٠'..'٩' -> '0' + (ch - '٠')
            else -> ch
        }
    }.joinToString("")

    fun toPersianDigits(raw: String): String = raw.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun formatToman(amountToman: Long): String {
        val formatted = NumberFormat.getNumberInstance(Locale.US).format(amountToman)
            .replace(",", "٬")
        return "${toPersianDigits(formatted)} تومان"
    }

    fun normalize(raw: String): String = toAsciiDigits(raw)
        .lowercase()
        .replace('ي', 'ی')
        .replace('ك', 'ک')
        .replace('\u200c', ' ')
        .replace('٬', ',')
        .replace(Regex("[«»\"'.!؟?;:]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()

    /**
     * Parses a Persian number phrase (words or mixed digits) such as:
     * "یک میلیون و دویست هزار", "دوازده میلیون", "1,200,000", "سه".
     */
    fun parsePersianNumber(phrase: String): Long? {
        val cleaned = normalize(phrase)
            .replace("تومان", " ")
            .replace("تومن", " ")
            .replace("ریال", " ")
            .replace(",", "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isEmpty()) return null

        val tokens = cleaned.split(' ').filter { it.isNotEmpty() && it != "و" }
        if (tokens.isEmpty()) return null

        // Pure numeric token
        if (tokens.size == 1 && tokens[0].all { it.isDigit() }) {
            return tokens[0].toLongOrNull()
        }

        var total = 0L
        var current = 0L
        var matchedAny = false

        for (tok in tokens) {
            val digitVal = tok.toLongOrNull()
            when {
                digitVal != null -> {
                    current += digitVal
                    matchedAny = true
                }
                tok in unitsMap -> {
                    current += unitsMap.getValue(tok)
                    matchedAny = true
                }
                tok in hundredsMap -> {
                    current += hundredsMap.getValue(tok)
                    matchedAny = true
                }
                tok in scalesMap -> {
                    val scale = scalesMap.getValue(tok)
                    val mult = if (current == 0L) 1L else current
                    total += mult * scale
                    current = 0L
                    matchedAny = true
                }
                else -> {
                    // Stop if an unrelated word appears after we already started parsing
                    if (matchedAny) break
                }
            }
        }
        return if (matchedAny) total + current else null
    }

    /**
     * Extracts price in Toman from Persian speech/text.
     * Supports both تومان/تومن and ریال (10 ریال = 1 تومان).
     * Returns null when price is absent or uncertain — never fabricates a price.
     */
    fun extractPriceToman(raw: String): Long? {
        val norm = normalize(raw)
        if ("قیمت نامشخص" in norm || "نامشخص" in norm && ("قیمت" in norm)) return null

        // Numeric + unit or word-phrase + unit
        val unitRegex = Regex("([^،؛]+?)\\s*(تومان|تومن|ریال)")
        val matches = unitRegex.findAll(norm).toList()
        for (match in matches) {
            val candidateSegment = match.groupValues[1].trim()
            val unit = match.groupValues[2]
            // Take the trailing numeric/word-number tokens right before the unit
            val words = candidateSegment.split(' ', '،').filter { it.isNotEmpty() }
            val numberTokens = mutableListOf<String>()
            for (i in words.lastIndex downTo 0) {
                val w = words[i]
                val cleanW = w.replace(",", "")
                val isNumPart = cleanW.all { it.isDigit() } && cleanW.isNotEmpty() ||
                    w in unitsMap || w in hundredsMap || w in scalesMap || w == "و"
                if (isNumPart) {
                    numberTokens.add(0, w)
                } else {
                    break
                }
            }
            while (numberTokens.firstOrNull() == "و") numberTokens.removeAt(0)
            if (numberTokens.isEmpty()) continue
            val value = parsePersianNumber(numberTokens.joinToString(" ")) ?: continue
            if (value <= 0L) continue
            return if (unit == "ریال") {
                if (value >= 10L) value / 10L else value
            } else {
                value
            }
        }
        return null
    }

    /**
     * Extracts stock count from Persian speech/text.
     * Handles: "سه جفت موجوده", "5 عدد موجود", "ناموجود", "موجودی 12".
     * Returns null when unknown — never invents stock.
     */
    fun extractStock(raw: String): Int? {
        val norm = normalize(raw)
        if ("ناموجود" in norm || "موجود نیست" in norm || "تموم شده" in norm) return 0

        val explicitLabel = Regex("موجودی\\s*([\\w\\d\\s]{1,20})")
        explicitLabel.find(norm)?.let { m ->
            val num = extractLeadingNumber(m.groupValues[1])
            if (num != null) return num.toInt().coerceAtLeast(0)
        }

        val unitRegex = Regex(
            "([^،؛]+?)\\s*(?:(?:جفت|عدد|بسته|کارتن|متر|کیلو|دست)\\s*(?:موجوده|موجود است|موجود|داریم|مونده)?|تا\\s*(?:موجوده|موجود است|موجود|داریم|مونده))"
        )
        unitRegex.findAll(norm).forEach { m ->
            val seg = m.groupValues[1].trim()
            val tailWords = seg.split(' ').filter { it.isNotEmpty() }
            val numTokens = mutableListOf<String>()
            for (i in tailWords.lastIndex downTo 0) {
                val w = tailWords[i]
                if ((w.all { it.isDigit() } && w.isNotEmpty()) || w in unitsMap || w in hundredsMap) {
                    numTokens.add(0, w)
                } else break
            }
            if (numTokens.isNotEmpty()) {
                val v = parsePersianNumber(numTokens.joinToString(" "))
                if (v != null && v in 0..100_000) return v.toInt()
            }
        }

        val standaloneMowjood = Regex("([\\d۰-۹]+|یک|یه|دو|سه|چهار|پنج|شش|هفت|هشت|نه|ده|یازده|دوازده|بیست|سی)\\s*(موجوده|موجود)")
        standaloneMowjood.find(norm)?.let { m ->
            val v = parsePersianNumber(m.groupValues[1])
            if (v != null && v in 0..100_000) return v.toInt()
        }

        return null
    }

    private fun extractLeadingNumber(text: String): Long? {
        val tokens = text.trim().split(' ').filter { it.isNotEmpty() }
        val numTokens = mutableListOf<String>()
        for (tok in tokens) {
            if (tok.all { it.isDigit() } || tok in unitsMap || tok in hundredsMap || tok == "و") {
                numTokens.add(tok)
            } else break
        }
        if (numTokens.isEmpty()) return null
        return parsePersianNumber(numTokens.joinToString(" "))
    }

    fun extractSize(raw: String): String {
        val ascii = toAsciiDigits(raw).replace('\u200c', ' ')
        val rangeRegex = Regex("(?:سایز|اندازه)\\s*([0-9]{1,3}\\s*(?:تا|-)\\s*[0-9]{1,3})")
        rangeRegex.find(ascii)?.let {
            return toPersianDigits(it.groupValues[1].replace("-", " تا ").replace(Regex("\\s+"), " ").trim())
        }
        val singleNumRegex = Regex("(?:سایز|اندازه)\\s*([0-9]{1,3}(?:\\.[0-9])?)")
        singleNumRegex.find(ascii)?.let {
            return toPersianDigits(it.groupValues[1].trim())
        }
        val wordSizeRegex = Regex("(?:سایز|اندازه)\\s*(کوچک|متوسط|بزرگ|مدیوم|لارج|ایکس لارج|فری سایز|xxl|xl|xs|sm|m|l|s)", RegexOption.IGNORE_CASE)
        wordSizeRegex.find(ascii)?.let {
            return it.groupValues[1].trim()
        }
        return ""
    }

    fun extractColor(raw: String): String {
        val norm = normalize(raw)
        val tokens = norm.split(' ', '،').filter { it.isNotEmpty() }.toSet()
        for ((canonical, aliases) in colorKeywords) {
            for (alias in aliases) {
                if (' ' in alias) {
                    if (" $alias " in " $norm ") return canonical
                } else if (alias in tokens) {
                    return canonical
                }
            }
        }
        return ""
    }

    fun extractBrand(raw: String): String {
        val norm = raw.replace('\u200c', ' ')
        val brandRegex = Regex("(?:برند|مارک)\\s+([^،,.;\\n]{2,24})")
        val match = brandRegex.find(norm) ?: return ""
        val candidate = match.groupValues[1]
            .split("سایز", "رنگ", "قیمت", "موجود")[0]
            .trim()
        return candidate.take(24)
    }

    fun suggestCategory(nameAndSpeech: String): String {
        val norm = normalize(nameAndSpeech)
        val tokens = norm.split(' ', '،').filter { it.isNotEmpty() }.toSet()
        for ((category, keywords) in categoryRules) {
            for (kw in keywords) {
                if (' ' in kw) {
                    if (" $kw " in " $norm ") return category
                } else if (kw in tokens || (kw.length >= 4 && tokens.any { it.startsWith(kw) })) {
                    return category
                }
            }
        }
        return ""
    }

    fun extractProductName(raw: String): String {
        val firstClause = raw
            .replace('\u200c', ' ')
            .split('،', ',', '؛', '\n')
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() } ?: return ""

        // Strip trailing known color/price/size/stock filler if the name is still meaningful
        var name = firstClause
            .replace(Regex("(?:برند|مارک)\\s+\\S+"), "")
            .replace(Regex("(?:سایز|اندازه)\\s+[0-9۰-۹]+(?:\\s*(?:تا|-)\\s*[0-9۰-۹]+)?"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        val color = extractColor(name)
        if (color.isNotEmpty() && name.endsWith(color)) {
            val trimmed = name.removeSuffix(color).trim()
            if (trimmed.length >= 3) name = trimmed
        }
        return name.take(60)
    }

    /**
     * Real RGB-to-Persian color classifier for photo inspection.
     * Returns null when the image is too ambiguous/noisy.
     */
    fun classifyColorFromRgb(r: Int, g: Int, b: Int): String {
        val rf = r / 255.0
        val gf = g / 255.0
        val bf = b / 255.0
        val maxC = max(rf, max(gf, bf))
        val minC = min(rf, min(gf, bf))
        val delta = maxC - minC
        val saturation = if (maxC == 0.0) 0.0 else delta / maxC

        if (maxC < 0.24) return "مشکی"
        if (maxC > 0.85 && saturation < 0.14) return "سفید"
        if (saturation < 0.16) return "طوسی"

        val hue = when {
            delta == 0.0 -> 0.0
            maxC == rf -> 60.0 * (((gf - bf) / delta) % 6.0)
            maxC == gf -> 60.0 * (((bf - rf) / delta) + 2.0)
            else -> 60.0 * (((rf - gf) / delta) + 4.0)
        }.let { if (it < 0.0) it + 360.0 else it }

        return when {
            hue < 18.0 || hue >= 340.0 -> "قرمز"
            hue < 42.0 -> if (maxC < 0.55) "قهوه‌ای" else "نارنجی"
            hue < 68.0 -> "زرد"
            hue < 165.0 -> "سبز"
            hue < 255.0 -> if (maxC < 0.45) "سرمه‌ای" else "آبی"
            hue < 305.0 -> "بنفش"
            else -> "صورتی"
        }
    }

    fun buildDraft(
        id: String,
        rawSpeech: String,
        photoAnalysis: PhotoAnalysisResult?,
        photoPath: String?,
        entryMode: StorefrontEntryMode,
        existingProducts: List<StorefrontProduct>,
        nowMillis: Long = System.currentTimeMillis()
    ): StorefrontProduct {
        val sources = mutableMapOf<String, FieldSource>()
        val uncertain = mutableSetOf<String>()
        val conflicts = mutableListOf<FieldConflict>()

        val speechName = if (rawSpeech.isNotBlank()) extractProductName(rawSpeech) else ""
        if (speechName.isNotBlank()) {
            sources[StorefrontField.NAME] = FieldSource.SPEECH
        } else {
            uncertain += StorefrontField.NAME
        }

        val brand = if (rawSpeech.isNotBlank()) extractBrand(rawSpeech) else ""
        if (brand.isNotBlank()) {
            sources[StorefrontField.BRAND] = FieldSource.SPEECH
        } else {
            // Never fabricate brand
            uncertain += StorefrontField.BRAND
        }

        val category = suggestCategory(rawSpeech)
        if (category.isNotBlank()) {
            sources[StorefrontField.CATEGORY] = FieldSource.APP_SUGGESTION
        } else {
            uncertain += StorefrontField.CATEGORY
        }

        val speechColor = if (rawSpeech.isNotBlank()) extractColor(rawSpeech) else ""
        val photoColor = photoAnalysis?.detectedColor?.takeIf { it.isNotBlank() }
        val finalColor: String
        when {
            speechColor.isNotBlank() && photoColor != null && speechColor != photoColor -> {
                finalColor = speechColor
                sources[StorefrontField.COLOR] = FieldSource.SPEECH
                uncertain += StorefrontField.COLOR
                conflicts += FieldConflict(
                    fieldKey = StorefrontField.COLOR,
                    fieldLabelFa = "رنگ",
                    photoValue = photoColor,
                    speechValue = speechColor,
                    resolved = false
                )
            }
            speechColor.isNotBlank() -> {
                finalColor = speechColor
                sources[StorefrontField.COLOR] = FieldSource.SPEECH
            }
            photoColor != null -> {
                finalColor = photoColor
                sources[StorefrontField.COLOR] = FieldSource.PHOTO
                // Color inferred purely from photo should be confirmed by seller
                uncertain += StorefrontField.COLOR
            }
            else -> {
                finalColor = ""
                uncertain += StorefrontField.COLOR
            }
        }

        val size = if (rawSpeech.isNotBlank()) extractSize(rawSpeech) else ""
        if (size.isNotBlank()) {
            sources[StorefrontField.SIZE] = FieldSource.SPEECH
        } else {
            uncertain += StorefrontField.SIZE
        }

        val priceToman = if (rawSpeech.isNotBlank()) extractPriceToman(rawSpeech) else null
        if (priceToman != null) {
            sources[StorefrontField.PRICE] = FieldSource.SPEECH
        } else {
            // Never fabricate price
            uncertain += StorefrontField.PRICE
        }

        val stock = if (rawSpeech.isNotBlank()) extractStock(rawSpeech) else null
        if (stock != null) {
            sources[StorefrontField.STOCK] = FieldSource.SPEECH
        } else {
            // Never fabricate stock
            uncertain += StorefrontField.STOCK
        }

        val description = buildString {
            if (rawSpeech.isNotBlank()) {
                append(rawSpeech.trim())
            } else if (photoAnalysis != null) {
                append(photoAnalysis.summaryFa)
            }
        }
        if (description.isNotBlank()) {
            sources[StorefrontField.DESCRIPTION] =
                if (rawSpeech.isNotBlank()) FieldSource.SPEECH else FieldSource.PHOTO
        } else {
            uncertain += StorefrontField.DESCRIPTION
        }

        val tags = buildList {
            if (category.isNotBlank()) add(category)
            if (finalColor.isNotBlank()) add(finalColor)
            if (size.isNotBlank()) add("سایز $size")
            add(STOREFRONT_DEMO_LABEL)
        }.distinct()
        sources[StorefrontField.TAGS] = FieldSource.APP_SUGGESTION

        val draft = StorefrontProduct(
            id = id,
            name = speechName,
            brand = brand,
            category = category,
            color = finalColor,
            size = size,
            priceToman = priceToman,
            stock = stock,
            description = description,
            tags = tags,
            fieldSources = sources,
            uncertainFields = uncertain,
            conflicts = conflicts,
            photoPath = photoPath,
            entryMode = entryMode,
            rawSpeech = rawSpeech.trim(),
            status = if (conflicts.isNotEmpty() || uncertain.contains(StorefrontField.PRICE) || uncertain.contains(StorefrontField.NAME)) {
                StorefrontStatus.NEEDS_REVIEW
            } else {
                StorefrontStatus.DRAFT
            },
            sellerApproved = false,
            updatedAtMillis = nowMillis,
            isDemo = true
        )

        val dup = SmartStorefrontOps.findPossibleDuplicate(draft, existingProducts)
        return if (dup != null) {
            draft.copy(
                duplicateOfId = dup.id,
                duplicateWarningFa = "محصول مشابه پیدا شد: «${dup.name.ifBlank { "بدون نام" }}» (${dup.status.titleFa}). پیش از انتشار بررسی کنید.",
                status = StorefrontStatus.NEEDS_REVIEW
            )
        } else {
            draft
        }
    }

    /** Splits multi-product input text into separate non-empty lines/entries. */
    fun splitMultiProductInput(raw: String): List<String> = raw
        .split('\n', '؛', ';')
        .map { it.trim() }
        .filter { it.length >= 2 }
}

object SmartStorefrontOps {
    fun summarize(products: List<StorefrontProduct>): StorefrontSummary = StorefrontSummary(
        total = products.size,
        published = products.count { it.status == StorefrontStatus.PUBLISHED },
        drafts = products.count { it.status == StorefrontStatus.DRAFT || it.status == StorefrontStatus.APPROVED },
        needsCompletion = products.count { it.status != StorefrontStatus.ARCHIVED && it.needsCompletion },
        outOfStock = products.count { it.status != StorefrontStatus.ARCHIVED && it.isOutOfStock },
        archived = products.count { it.status == StorefrontStatus.ARCHIVED }
    )

    fun findPossibleDuplicate(
        candidate: StorefrontProduct,
        existing: List<StorefrontProduct>
    ): StorefrontProduct? {
        val candName = SmartStorefrontParser.normalize(candidate.name)
        if (candName.length < 3) return null
        val candTokens = candName.split(' ').filter { it.length >= 2 }.toSet()
        return existing.firstOrNull { other ->
            if (other.id == candidate.id || other.status == StorefrontStatus.ARCHIVED) return@firstOrNull false
            val otherName = SmartStorefrontParser.normalize(other.name)
            if (otherName.isEmpty()) return@firstOrNull false
            if (otherName == candName) return@firstOrNull true
            val otherTokens = otherName.split(' ').filter { it.length >= 2 }.toSet()
            val overlap = candTokens.intersect(otherTokens).size
            val minSize = min(candTokens.size, otherTokens.size)
            minSize >= 2 && overlap.toDouble() / minSize.toDouble() >= 0.75 &&
                (candidate.category.isBlank() || other.category.isBlank() || candidate.category == other.category)
        }
    }

    fun resolveConflict(
        product: StorefrontProduct,
        fieldKey: String,
        chosenValue: String,
        chosenSource: FieldSource
    ): StorefrontProduct {
        val updatedConflicts = product.conflicts.map {
            if (it.fieldKey == fieldKey) it.copy(resolved = true) else it
        }
        val updatedSources = product.fieldSources.toMutableMap().apply {
            this[fieldKey] = chosenSource
        }
        val updatedUncertain = product.uncertainFields - fieldKey
        val next = when (fieldKey) {
            StorefrontField.COLOR -> product.copy(color = chosenValue)
            else -> product
        }
        return next.copy(
            conflicts = updatedConflicts,
            fieldSources = updatedSources,
            uncertainFields = updatedUncertain,
            updatedAtMillis = System.currentTimeMillis()
        )
    }

    /**
     * Enforces the hard product rule:
     * Publishing is IMPOSSIBLE without explicit seller touch approval,
     * a non-blank name, a valid price, and zero unresolved photo/speech conflicts.
     */
    fun publish(
        product: StorefrontProduct,
        sellerTouchConfirmed: Boolean
    ): PublishOutcome {
        if (!sellerTouchConfirmed) {
            return PublishOutcome(
                success = false,
                product = product,
                messageFa = "انتشار بدون تأیید لمسی فروشنده مجاز نیست."
            )
        }
        if (product.name.isBlank()) {
            return PublishOutcome(
                success = false,
                product = product.copy(status = StorefrontStatus.NEEDS_REVIEW),
                messageFa = "نام محصول خالی است؛ پیش از انتشار کامل کنید."
            )
        }
        if (product.priceToman == null || product.priceToman <= 0L) {
            return PublishOutcome(
                success = false,
                product = product.copy(status = StorefrontStatus.NEEDS_REVIEW),
                messageFa = "قیمت محصول نامشخص است؛ قیمت واقعی را وارد کنید."
            )
        }
        if (product.hasUnresolvedConflicts) {
            return PublishOutcome(
                success = false,
                product = product.copy(status = StorefrontStatus.NEEDS_REVIEW),
                messageFa = "تناقض عکس و گفتار هنوز تعیین‌تکلیف نشده است."
            )
        }
        val now = System.currentTimeMillis()
        val published = product.copy(
            status = if (product.isOutOfStock) StorefrontStatus.OUT_OF_STOCK else StorefrontStatus.PUBLISHED,
            sellerApproved = true,
            priceConfirmedAtMillis = now,
            updatedAtMillis = now
        )
        return PublishOutcome(
            success = true,
            product = published,
            messageFa = "محصول با تأیید لمسی فروشنده در ویترین نمایشی محلی منتشر شد."
        )
    }

    fun approveForLater(product: StorefrontProduct): StorefrontProduct {
        val now = System.currentTimeMillis()
        return product.copy(
            status = if (product.isOutOfStock) StorefrontStatus.OUT_OF_STOCK else StorefrontStatus.APPROVED,
            sellerApproved = true,
            priceConfirmedAtMillis = if ((product.priceToman ?: 0L) > 0L) now else product.priceConfirmedAtMillis,
            updatedAtMillis = now
        )
    }

    fun markOutOfStock(product: StorefrontProduct): StorefrontProduct = product.copy(
        stock = 0,
        status = if (product.sellerApproved) StorefrontStatus.OUT_OF_STOCK else product.status,
        updatedAtMillis = System.currentTimeMillis()
    )

    fun restock(product: StorefrontProduct, stock: Int): StorefrontProduct = product.copy(
        stock = max(0, stock),
        status = if (stock > 0 && product.status == StorefrontStatus.OUT_OF_STOCK)
            StorefrontStatus.PUBLISHED else product.status,
        updatedAtMillis = System.currentTimeMillis()
    )

    /** عکس تکراری: همان مسیر عکس محلی در محصول دیگری. */
    fun findSamePhoto(photoPath: String?, existing: List<StorefrontProduct>, exceptId: String? = null): StorefrontProduct? =
        if (photoPath.isNullOrBlank()) null else existing.firstOrNull {
            it.id != exceptId && it.photoPath == photoPath && it.status != StorefrontStatus.ARCHIVED
        }

    /** دسته‌های موجود برای فیلتر ویترین مشتری. */
    fun categories(products: List<StorefrontProduct>): List<String> =
        products.filter { it.isCustomerVisible }.map { it.category.trim() }
            .filter { it.isNotEmpty() }.distinct().sorted()

    /** نمای مشتری آماده اتصال آزمایشی به جست‌وجوی کسب‌وکار محلی (فقط تأییدشده‌ها). */
    fun customerItems(
        products: List<StorefrontProduct>, query: String = "", category: String? = null
    ): List<CustomerStorefrontItem> = filterProducts(products, query, category = category, customerOnly = true)
        .mapNotNull { it.toCustomerItem() }

    /** ورود دسته‌ای: هر خط یک پیش‌نویس؛ تکراری احتمالی نسبت به موجودها و همان دسته علامت می‌خورد. */
    fun batchImport(
        raw: String, existing: List<StorefrontProduct>, idPrefix: String, startIndex: Int = 1
    ): List<StorefrontProduct> {
        val acc = existing.toMutableList(); val out = mutableListOf<StorefrontProduct>()
        SmartStorefrontParser.splitMultiProductInput(raw).forEachIndexed { i, line ->
            val draft = SmartStorefrontParser.buildDraft(
                id = "$idPrefix-${startIndex + i}", rawSpeech = line, photoAnalysis = null,
                photoPath = null, entryMode = StorefrontEntryMode.MULTI, existingProducts = acc
            )
            out += draft; acc += draft
        }
        return out
    }

    fun archive(product: StorefrontProduct): StorefrontProduct =
        product.copy(
            status = StorefrontStatus.ARCHIVED,
            updatedAtMillis = System.currentTimeMillis()
        )

    fun filterProducts(
        products: List<StorefrontProduct>,
        query: String,
        statusFilter: StorefrontStatus? = null,
        publishedOnly: Boolean = false,
        category: String? = null,
        customerOnly: Boolean = false
    ): List<StorefrontProduct> {
        val needle = SmartStorefrontParser.normalize(query)
        return products.filter { p ->
            if (customerOnly && !p.isCustomerVisible) return@filter false
            if (publishedOnly && p.status != StorefrontStatus.PUBLISHED) return@filter false
            if (statusFilter != null && p.effectiveStatus != statusFilter) return@filter false
            if (!category.isNullOrBlank() && p.category != category) return@filter false
            if (needle.isEmpty()) return@filter true
            val haystack = SmartStorefrontParser.normalize(
                "${p.name} ${p.brand} ${p.category} ${p.color} ${p.size} ${p.description} ${p.tags.joinToString(" ")}"
            )
            needle in haystack
        }.sortedByDescending { it.updatedAtMillis }
    }

    private fun b64(value: String): String =
        java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(value.toByteArray(Charsets.UTF_8))

    private fun unb64(value: String): String =
        String(java.util.Base64.getUrlDecoder().decode(value), Charsets.UTF_8)

    fun encodeProducts(products: List<StorefrontProduct>): String {
        return products.joinToString("\n") { p ->
            val tagsEnc = p.tags.joinToString(",") { b64(it) }
            val sourcesEnc = p.fieldSources.entries.joinToString(",") { (k, v) -> "${b64(k)}:${v.name}" }
            val uncertainEnc = p.uncertainFields.joinToString(",") { b64(it) }
            val conflictsEnc = p.conflicts.joinToString(",") { c ->
                listOf(
                    b64(c.fieldKey),
                    b64(c.fieldLabelFa),
                    b64(c.photoValue),
                    b64(c.speechValue),
                    if (c.resolved) "1" else "0"
                ).joinToString(":")
            }
            listOf(
                b64(p.id),
                b64(p.name),
                b64(p.brand),
                b64(p.category),
                b64(p.color),
                b64(p.size),
                p.priceToman?.toString().orEmpty(),
                p.stock?.toString().orEmpty(),
                b64(p.description),
                tagsEnc,
                sourcesEnc,
                uncertainEnc,
                conflictsEnc,
                p.duplicateOfId?.let { b64(it) }.orEmpty(),
                p.duplicateWarningFa?.let { b64(it) }.orEmpty(),
                p.photoPath?.let { b64(it) }.orEmpty(),
                p.entryMode.name,
                b64(p.rawSpeech),
                p.status.name,
                if (p.sellerApproved) "1" else "0",
                p.updatedAtMillis.toString(),
                if (p.isDemo) "1" else "0",
                p.priceConfirmedAtMillis?.toString().orEmpty()
            ).joinToString("|")
        }
    }

    fun decodeProducts(encoded: String?): List<StorefrontProduct> {
        if (encoded.isNullOrBlank()) return emptyList()
        return encoded.lineSequence().filter { it.isNotBlank() }.mapNotNull { line ->
            runCatching {
                val f = line.split('|')
                if (f.size < 22) return@runCatching null
                val tags = if (f[9].isEmpty()) emptyList() else f[9].split(',').map { unb64(it) }
                val fieldSources = mutableMapOf<String, FieldSource>()
                if (f[10].isNotEmpty()) {
                    f[10].split(',').forEach { pair ->
                        val parts = pair.split(':')
                        if (parts.size == 2) {
                            runCatching { FieldSource.valueOf(parts[1]) }.getOrNull()?.let { src ->
                                fieldSources[unb64(parts[0])] = src
                            }
                        }
                    }
                }
                val uncertain = if (f[11].isEmpty()) emptySet() else f[11].split(',').map { unb64(it) }.toSet()
                val conflicts = if (f[12].isEmpty()) emptyList() else f[12].split(',').mapNotNull { item ->
                    val cp = item.split(':')
                    if (cp.size == 5) {
                        FieldConflict(
                            fieldKey = unb64(cp[0]),
                            fieldLabelFa = unb64(cp[1]),
                            photoValue = unb64(cp[2]),
                            speechValue = unb64(cp[3]),
                            resolved = cp[4] == "1"
                        )
                    } else null
                }
                StorefrontProduct(
                    id = unb64(f[0]),
                    name = unb64(f[1]),
                    brand = unb64(f[2]),
                    category = unb64(f[3]),
                    color = unb64(f[4]),
                    size = unb64(f[5]),
                    priceToman = f[6].toLongOrNull(),
                    stock = f[7].toIntOrNull(),
                    description = unb64(f[8]),
                    tags = tags,
                    fieldSources = fieldSources,
                    uncertainFields = uncertain,
                    conflicts = conflicts,
                    duplicateOfId = f[13].takeIf { it.isNotEmpty() }?.let { unb64(it) },
                    duplicateWarningFa = f[14].takeIf { it.isNotEmpty() }?.let { unb64(it) },
                    photoPath = f[15].takeIf { it.isNotEmpty() }?.let { unb64(it) },
                    entryMode = runCatching { StorefrontEntryMode.valueOf(f[16]) }.getOrDefault(StorefrontEntryMode.SPEECH),
                    rawSpeech = unb64(f[17]),
                    status = runCatching { StorefrontStatus.valueOf(f[18]) }.getOrDefault(StorefrontStatus.DRAFT),
                    sellerApproved = f[19] == "1",
                    updatedAtMillis = f[20].toLongOrNull() ?: 0L,
                    isDemo = f[21] == "1",
                    priceConfirmedAtMillis = f.getOrNull(22)?.toLongOrNull()
                )
            }.getOrNull()
        }.toList()
    }
}

/**
 * Business-room-only local store on phone.
 * Strictly separated from personal SharedPreferences; zero network or server sync.
 */
object LocalStorefrontStore {
    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadAll(context: Context): List<StorefrontProduct> =
        SmartStorefrontOps.decodeProducts(prefs(context).getString(KEY_PRODUCTS, null))

    fun loadPublished(context: Context): List<StorefrontProduct> =
        loadAll(context).filter { it.status == StorefrontStatus.PUBLISHED }

    /** اتصال آزمایشی محلی به جست‌وجوی کسب‌وکار: فقط نمای امن محصولات تأییدشده. */
    fun loadCustomerItems(context: Context): List<CustomerStorefrontItem> =
        SmartStorefrontOps.customerItems(loadAll(context))

    fun saveAll(context: Context, products: List<StorefrontProduct>) {
        prefs(context).edit()
            .putString(KEY_PRODUCTS, SmartStorefrontOps.encodeProducts(products))
            .apply()
    }

    fun nextId(context: Context): String {
        val p = prefs(context)
        val next = p.getInt(KEY_NEXT_ID, 1)
        p.edit().putInt(KEY_NEXT_ID, next + 1).apply()
        return "sf-$next"
    }

    fun upsert(context: Context, product: StorefrontProduct): List<StorefrontProduct> {
        val current = loadAll(context).toMutableList()
        val idx = current.indexOfFirst { it.id == product.id }
        if (idx >= 0) current[idx] = product else current.add(0, product)
        saveAll(context, current)
        return current
    }

    fun photoDirectory(context: Context): File =
        File(context.applicationContext.filesDir, "storefront_photos").apply { mkdirs() }
}
