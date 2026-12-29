package ir.baios.toolbox.club

import android.content.Context
import ir.baios.toolbox.rooms.AppRoom
import java.util.UUID

const val CLUB_MAX_TEXT = 120
const val CLUB_MAX_POINTS = 100_000

data class ClubMembership(
    val id: String,
    val labelFa: String,
    val code: String,
    val points: Int,
    val noteFa: String = "",
    val room: AppRoom,
    val isDemo: Boolean = true
) {
    val tierFa: String
        get() = when {
            points >= 200 -> "طلایی"
            points >= 100 -> "نقره‌ای"
            else -> "پایه"
        }
}

data class ClubOffer(
    val id: String,
    val titleFa: String,
    val shopOrConditionFa: String,
    val requiredPoints: Int,
    val active: Boolean = true,
    val favorite: Boolean = false,
    val room: AppRoom,
    val isDemo: Boolean = true
)

/**
 * Pure Kotlin model & escaped codec for «باشگاه مشتریان».
 * - LIFE room: customer sees local demo memberships, points, and demo offers.
 * - BUSINESS room: shop owner manages demo members, points, and demo offers.
 * - Zero real customer data, zero real memberships, zero messages, zero calls,
 *   zero payments, zero shop connections, zero server uploads.
 */
object CustomerClubOps {
    private const val REC_SEP = '\n'
    private const val FIELD_SEP = '\t'

    fun toLatinDigits(raw: String): String = raw.map { ch ->
        when (ch) {
            in '۰'..'۹' -> '0' + (ch - '۰')
            in '٠'..'٩' -> '0' + (ch - '٠')
            else -> ch
        }
    }.joinToString("")

    fun toPersianDigits(raw: String): String = raw.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun numberFa(value: Int): String = toPersianDigits(value.toString())

    fun sanitize(raw: String, maxLen: Int = CLUB_MAX_TEXT): String =
        raw.replace(Regex("[\\r\\n\\t]+"), " ").replace(Regex("\\s+"), " ").trim().take(maxLen)

    fun parsePoints(raw: String): Int? {
        val cleaned = toLatinDigits(raw).replace(",", "").replace("،", "").trim()
        val parsed = cleaned.toIntOrNull() ?: return null
        return if (parsed in 0..CLUB_MAX_POINTS) parsed else null
    }

    fun starterMembers(room: AppRoom): List<ClubMembership> =
        if (room == AppRoom.BUSINESS) {
            listOf(
                ClubMembership("bm-1", "عضو نمایشی ۱", "DEMO-01", 120, "نمونه نمایشی مغازه", AppRoom.BUSINESS, isDemo = true),
                ClubMembership("bm-2", "عضو نمایشی ۲", "DEMO-02", 65, "نمونه نمایشی برای آزمون امتیاز", AppRoom.BUSINESS, isDemo = true),
                ClubMembership("bm-3", "عضو نمایشی ۳", "DEMO-03", 210, "نمونه نمایشی سطح طلایی", AppRoom.BUSINESS, isDemo = true)
            )
        } else {
            listOf(
                ClubMembership("lm-1", "نانوایی آزمایشی محله", "DEMO-L1", 80, "کارت عضویت نمایشی روی گوشی", AppRoom.LIFE, isDemo = true),
                ClubMembership("lm-2", "کتاب‌فروشی نمایشی", "DEMO-L2", 140, "نمونه نمایشی بدون اتصال واقعی", AppRoom.LIFE, isDemo = true)
            )
        }

    fun starterOffers(room: AppRoom): List<ClubOffer> =
        if (room == AppRoom.BUSINESS) {
            listOf(
                ClubOffer("bo-1", "تخفیف نمایشی خرید بعدی", "شرایط نمایشی — نیاز به ۱۰۰ امتیاز", 100, active = true, room = AppRoom.BUSINESS, isDemo = true),
                ClubOffer("bo-2", "پیشنهاد نمایشی عضو وفادار", "شرایط نمایشی — نیاز به ۲۰۰ امتیاز", 200, active = true, room = AppRoom.BUSINESS, isDemo = true)
            )
        } else {
            listOf(
                ClubOffer("lo-1", "پیشنهاد نمایشی نان تازه", "نانوایی آزمایشی محله · ۵۰ امتیاز", 50, active = true, room = AppRoom.LIFE, isDemo = true),
                ClubOffer("lo-2", "پیشنهاد نمایشی تخفیف کتاب", "کتاب‌فروشی نمایشی · ۱۲۰ امتیاز", 120, active = true, room = AppRoom.LIFE, isDemo = true)
            )
        }

    fun addMember(
        members: List<ClubMembership>,
        room: AppRoom,
        rawLabel: String,
        rawCode: String,
        rawPoints: String,
        rawNote: String,
        id: String = UUID.randomUUID().toString()
    ): Pair<List<ClubMembership>, ClubMembership?> {
        val label = sanitize(rawLabel, 64)
        val code = sanitize(rawCode, 24).ifBlank { "DEMO" }
        val points = parsePoints(rawPoints) ?: return members to null
        val note = sanitize(rawNote)
        if (label.isBlank() || members.any { it.id == id }) return members to null
        val created = ClubMembership(id, label, code, points, note, room, isDemo = true)
        return (listOf(created) + members) to created
    }

    fun adjustPoints(
        members: List<ClubMembership>,
        room: AppRoom,
        memberId: String,
        delta: Int
    ): Pair<List<ClubMembership>, Boolean> {
        var changed = false
        val updated = members.map { m ->
            if (m.id == memberId && m.room == room) {
                val next = (m.points + delta).coerceIn(0, CLUB_MAX_POINTS)
                changed = next != m.points
                m.copy(points = next)
            } else {
                m
            }
        }
        return updated to changed
    }

    fun updateMember(
        members: List<ClubMembership>,
        room: AppRoom,
        memberId: String,
        rawLabel: String,
        rawCode: String,
        rawPoints: String,
        rawNote: String
    ): Pair<List<ClubMembership>, Boolean> {
        val label = sanitize(rawLabel, 64)
        val code = sanitize(rawCode, 24).ifBlank { "DEMO" }
        val points = parsePoints(rawPoints) ?: return members to false
        val note = sanitize(rawNote)
        if (label.isBlank()) return members to false
        var changed = false
        val updated = members.map { m ->
            if (m.id == memberId && m.room == room) {
                changed = true
                m.copy(labelFa = label, code = code, points = points, noteFa = note)
            } else {
                m
            }
        }
        return updated to changed
    }

    fun removeMember(
        members: List<ClubMembership>,
        room: AppRoom,
        memberId: String
    ): Pair<List<ClubMembership>, Boolean> {
        val updated = members.filterNot { it.id == memberId && it.room == room }
        return updated to (updated.size != members.size)
    }

    fun addOffer(
        offers: List<ClubOffer>,
        room: AppRoom,
        rawTitle: String,
        rawCondition: String,
        rawRequiredPoints: String,
        id: String = UUID.randomUUID().toString()
    ): Pair<List<ClubOffer>, ClubOffer?> {
        val title = sanitize(rawTitle, 80)
        val cond = sanitize(rawCondition, CLUB_MAX_TEXT).ifBlank { "شرایط نمایشی" }
        val reqPoints = parsePoints(rawRequiredPoints) ?: return offers to null
        if (title.isBlank() || offers.any { it.id == id }) return offers to null
        val created = ClubOffer(id, title, cond, reqPoints, active = true, favorite = false, room = room, isDemo = true)
        return (listOf(created) + offers) to created
    }

    fun toggleOfferFavorite(
        offers: List<ClubOffer>,
        room: AppRoom,
        offerId: String
    ): Pair<List<ClubOffer>, Boolean> {
        var changed = false
        val updated = offers.map { o ->
            if (o.id == offerId && o.room == room) {
                changed = true
                o.copy(favorite = !o.favorite)
            } else {
                o
            }
        }
        return updated to changed
    }

    fun toggleOfferActive(
        offers: List<ClubOffer>,
        room: AppRoom,
        offerId: String
    ): Pair<List<ClubOffer>, Boolean> {
        var changed = false
        val updated = offers.map { o ->
            if (o.id == offerId && o.room == room) {
                changed = true
                o.copy(active = !o.active)
            } else {
                o
            }
        }
        return updated to changed
    }

    fun removeOffer(
        offers: List<ClubOffer>,
        room: AppRoom,
        offerId: String
    ): Pair<List<ClubOffer>, Boolean> {
        val updated = offers.filterNot { it.id == offerId && it.room == room }
        return updated to (updated.size != offers.size)
    }

    private fun escape(s: String): String =
        s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "")

    private fun unescape(s: String): String = buildString(s.length) {
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '\\' && i + 1 < s.length) {
                when (s[i + 1]) {
                    '\\' -> append('\\')
                    't' -> append('\t')
                    'n' -> append('\n')
                    else -> append(s[i + 1])
                }
                i += 2
            } else {
                append(ch)
                i += 1
            }
        }
    }

    fun encodeMembers(items: List<ClubMembership>): String =
        items.joinToString(REC_SEP.toString()) { m ->
            listOf(
                escape(m.id), escape(m.room.id), escape(m.labelFa),
                escape(m.code), m.points.toString(), escape(m.noteFa), m.isDemo.toString()
            ).joinToString(FIELD_SEP.toString())
        }

    fun decodeMembers(raw: String?, expectedRoom: AppRoom): List<ClubMembership> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(REC_SEP).mapNotNull { line ->
            val p = line.split(FIELD_SEP)
            if (p.size < 7) return@mapNotNull null
            val room = AppRoom.fromId(unescape(p[1]))
            if (room != expectedRoom) return@mapNotNull null
            val pts = p[4].toIntOrNull()?.coerceIn(0, CLUB_MAX_POINTS) ?: return@mapNotNull null
            val label = sanitize(unescape(p[2]), 64)
            if (label.isBlank()) return@mapNotNull null
            ClubMembership(
                id = unescape(p[0]),
                labelFa = label,
                code = sanitize(unescape(p[3]), 24),
                points = pts,
                noteFa = sanitize(unescape(p[5])),
                room = room,
                isDemo = p[6].toBooleanStrictOrNull() ?: true
            )
        }
    }

    fun encodeOffers(items: List<ClubOffer>): String =
        items.joinToString(REC_SEP.toString()) { o ->
            listOf(
                escape(o.id), escape(o.room.id), escape(o.titleFa),
                escape(o.shopOrConditionFa), o.requiredPoints.toString(),
                o.active.toString(), o.favorite.toString(), o.isDemo.toString()
            ).joinToString(FIELD_SEP.toString())
        }

    fun decodeOffers(raw: String?, expectedRoom: AppRoom): List<ClubOffer> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(REC_SEP).mapNotNull { line ->
            val p = line.split(FIELD_SEP)
            if (p.size < 8) return@mapNotNull null
            val room = AppRoom.fromId(unescape(p[1]))
            if (room != expectedRoom) return@mapNotNull null
            val req = p[4].toIntOrNull()?.coerceIn(0, CLUB_MAX_POINTS) ?: return@mapNotNull null
            val title = sanitize(unescape(p[2]), 80)
            if (title.isBlank()) return@mapNotNull null
            ClubOffer(
                id = unescape(p[0]),
                titleFa = title,
                shopOrConditionFa = sanitize(unescape(p[3])),
                requiredPoints = req,
                active = p[5].toBooleanStrictOrNull() ?: true,
                favorite = p[6].toBooleanStrictOrNull() ?: false,
                room = room,
                isDemo = p[7].toBooleanStrictOrNull() ?: true
            )
        }
    }
}

/**
 * Isolated local-only SharedPreferences storage per room.
 * Personal (LIFE) and business (BUSINESS) club data never share a file.
 */
object LocalCustomerClubStore {
    private const val KEY_SEEDED = "seeded-v1"
    private const val KEY_MEMBERS = "members-v1"
    private const val KEY_OFFERS = "offers-v1"

    private fun prefsName(room: AppRoom): String =
        if (room == AppRoom.BUSINESS) "baios-customer-club-business"
        else "baios-customer-club-life"

    private fun prefs(context: Context, room: AppRoom) =
        context.getSharedPreferences(prefsName(room), Context.MODE_PRIVATE)

    private fun ensureSeeded(context: Context, room: AppRoom) {
        val p = prefs(context, room)
        if (!p.getBoolean(KEY_SEEDED, false)) {
            p.edit()
                .putString(KEY_MEMBERS, CustomerClubOps.encodeMembers(CustomerClubOps.starterMembers(room)))
                .putString(KEY_OFFERS, CustomerClubOps.encodeOffers(CustomerClubOps.starterOffers(room)))
                .putBoolean(KEY_SEEDED, true)
                .apply()
        }
    }

    fun loadMembers(context: Context, room: AppRoom): List<ClubMembership> {
        ensureSeeded(context, room)
        return CustomerClubOps.decodeMembers(prefs(context, room).getString(KEY_MEMBERS, null), room)
    }

    fun saveMembers(context: Context, room: AppRoom, members: List<ClubMembership>) {
        prefs(context, room).edit()
            .putString(KEY_MEMBERS, CustomerClubOps.encodeMembers(members.filter { it.room == room }))
            .putBoolean(KEY_SEEDED, true)
            .apply()
    }

    fun loadOffers(context: Context, room: AppRoom): List<ClubOffer> {
        ensureSeeded(context, room)
        return CustomerClubOps.decodeOffers(prefs(context, room).getString(KEY_OFFERS, null), room)
    }

    fun saveOffers(context: Context, room: AppRoom, offers: List<ClubOffer>) {
        prefs(context, room).edit()
            .putString(KEY_OFFERS, CustomerClubOps.encodeOffers(offers.filter { it.room == room }))
            .putBoolean(KEY_SEEDED, true)
            .apply()
    }
}
