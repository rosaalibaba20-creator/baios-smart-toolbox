package ir.baios.toolbox.tickets

import android.content.Context
import kotlin.math.abs

const val TICKET_DEMO_LABEL = "نمایشی"
const val DEFAULT_HOLD_MINUTES = 15L

data class CapacityOffer(
    val id: String,
    val shopName: String,
    val title: String,
    val priceLabel: String,
    val capacity: Int,
    val baseBooked: Int,
    val endsAt: String,
    val holdMinutes: Long = DEFAULT_HOLD_MINUTES,
    val isDemo: Boolean = true
)

data class CapacityTicket(
    val ticketId: String,
    val shortCode: String,
    val offerId: String,
    val shopName: String,
    val offerTitle: String,
    val issuedAtMs: Long,
    val holdUntilMs: Long,
    val isDemo: Boolean = true
)

data class WaitlistEntry(
    val offerId: String,
    val position: Int,
    val joinedAtMs: Long,
    val isDemo: Boolean = true
)

/**
 * 100% synthetic demo offers for "بلیت ظرفیت زنده".
 * All capacity figures, short ticket codes, hold timers, and waitlists stay on device.
 * No real merchants, payments, or server calls exist here.
 */
object CapacityDemoCatalog {
    val offers: List<CapacityOffer> = listOf(
        CapacityOffer(
            id = "cap-bakery-morning",
            shopName = "نانوایی نمونه آفتاب",
            title = "سبد نمایشی نان تازه صبح",
            priceLabel = "۹۰٬۰۰۰ تومان (نمایشی)",
            capacity = 8,
            baseBooked = 5,
            endsAt = "امروز ساعت ۱۱:۳۰ (نمایشی)",
            holdMinutes = 15L
        ),
        CapacityOffer(
            id = "cap-cafe-hour",
            shopName = "کافه نمونه سرو",
            title = "میز نمایشی عصرانه با ۲۰٪ تخفیف",
            priceLabel = "۱۲۰٬۰۰۰ تومان (نمایشی)",
            capacity = 6,
            baseBooked = 4,
            endsAt = "امروز ساعت ۱۹:۰۰ (نمایشی)",
            holdMinutes = 15L
        ),
        CapacityOffer(
            id = "cap-books-event",
            shopName = "کتاب‌فروشی نمونه برگ",
            title = "بسته نمایشی کتاب منتخب ماه",
            priceLabel = "۱۸۰٬۰۰۰ تومان (نمایشی)",
            capacity = 5,
            baseBooked = 5,
            endsAt = "فردا ساعت ۲۰:۰۰ (نمایشی)",
            holdMinutes = 15L
        )
    )

    fun offerById(id: String): CapacityOffer? = offers.firstOrNull { it.id == id }
}

/** Pure local state transitions for live-looking capacity tickets, auto-release, and waitlist. */
object CapacityTicketOps {
    private const val FIELD_SEP = "\u001F"
    private const val RECORD_SEP = "\u001E"

    private fun sanitize(text: String): String =
        text.replace(FIELD_SEP, " ").replace(RECORD_SEP, " ").replace("\n", " ").trim()

    fun activeTicketForOffer(tickets: List<CapacityTicket>, offerId: String): CapacityTicket? =
        tickets.firstOrNull { it.offerId == offerId }

    fun remainingSeats(offer: CapacityOffer, activeTickets: List<CapacityTicket>): Int {
        val userSeat = if (activeTicketForOffer(activeTickets, offer.id) != null) 1 else 0
        return (offer.capacity - offer.baseBooked - userSeat).coerceAtLeast(0)
    }

    fun isFull(offer: CapacityOffer, activeTickets: List<CapacityTicket>): Boolean =
        activeTicketForOffer(activeTickets, offer.id) == null && offer.baseBooked >= offer.capacity

    fun remainingHoldSeconds(ticket: CapacityTicket, nowMs: Long): Long =
        ((ticket.holdUntilMs - nowMs) / 1000L).coerceAtLeast(0L)

    fun formatCountdown(totalSeconds: Long): String {
        val safe = totalSeconds.coerceAtLeast(0L)
        val minutes = safe / 60L
        val seconds = safe % 60L
        return "%02d:%02d".format(minutes, seconds)
    }

    fun generateShortCode(offerId: String, issuedAtMs: Long, existingCodes: Set<String>): String {
        var attempt = 0
        while (true) {
            val hash = abs((offerId + "#" + issuedAtMs + "#" + attempt).hashCode())
            val num = 1000 + (hash % 9000)
            val code = "B-$num"
            if (code !in existingCodes) return code
            attempt++
        }
    }

    /** Automatically releases any ticket whose short hold window has expired (no-show). */
    fun releaseExpiredTickets(
        tickets: List<CapacityTicket>,
        nowMs: Long
    ): Pair<List<CapacityTicket>, Int> {
        val active = tickets.filter { it.holdUntilMs > nowMs }
        val releasedCount = tickets.size - active.size
        return active to releasedCount
    }

    fun claimTicket(
        offer: CapacityOffer,
        currentTickets: List<CapacityTicket>,
        nowMs: Long
    ): Pair<List<CapacityTicket>, CapacityTicket?> {
        val (active, _) = releaseExpiredTickets(currentTickets, nowMs)
        if (activeTicketForOffer(active, offer.id) != null) return active to null
        if (isFull(offer, active)) return active to null

        val existingCodes = active.map { it.shortCode }.toSet()
        val shortCode = generateShortCode(offer.id, nowMs, existingCodes)
        val ticket = CapacityTicket(
            ticketId = "tkt-${offer.id}-$nowMs",
            shortCode = shortCode,
            offerId = offer.id,
            shopName = offer.shopName,
            offerTitle = offer.title,
            issuedAtMs = nowMs,
            holdUntilMs = nowMs + offer.holdMinutes * 60_000L,
            isDemo = true
        )
        return (listOf(ticket) + active) to ticket
    }

    fun releaseTicket(tickets: List<CapacityTicket>, offerId: String): Pair<List<CapacityTicket>, Boolean> {
        if (tickets.none { it.offerId == offerId }) return tickets to false
        return tickets.filterNot { it.offerId == offerId } to true
    }

    fun joinWaitlist(
        waitlist: List<WaitlistEntry>,
        offer: CapacityOffer,
        activeTickets: List<CapacityTicket>,
        nowMs: Long
    ): Pair<List<WaitlistEntry>, WaitlistEntry?> {
        if (!isFull(offer, activeTickets)) return waitlist to null
        if (waitlist.any { it.offerId == offer.id }) return waitlist to null
        val position = 1 + (abs(offer.id.hashCode()) % 3)
        val entry = WaitlistEntry(
            offerId = offer.id,
            position = position,
            joinedAtMs = nowMs,
            isDemo = true
        )
        return (waitlist + entry) to entry
    }

    fun leaveWaitlist(waitlist: List<WaitlistEntry>, offerId: String): Pair<List<WaitlistEntry>, Boolean> {
        if (waitlist.none { it.offerId == offerId }) return waitlist to false
        return waitlist.filterNot { it.offerId == offerId } to true
    }

    fun encodeTickets(tickets: List<CapacityTicket>): String =
        tickets.joinToString(RECORD_SEP) { t ->
            listOf(
                sanitize(t.ticketId),
                sanitize(t.shortCode),
                sanitize(t.offerId),
                sanitize(t.shopName),
                sanitize(t.offerTitle),
                t.issuedAtMs.toString(),
                t.holdUntilMs.toString()
            ).joinToString(FIELD_SEP)
        }

    fun decodeTickets(raw: String?): List<CapacityTicket> =
        raw.orEmpty()
            .split(RECORD_SEP)
            .mapNotNull { record ->
                if (record.isBlank()) return@mapNotNull null
                val parts = record.split(FIELD_SEP)
                if (parts.size < 7) return@mapNotNull null
                val issued = parts[5].toLongOrNull() ?: return@mapNotNull null
                val holdUntil = parts[6].toLongOrNull() ?: return@mapNotNull null
                CapacityTicket(
                    ticketId = parts[0],
                    shortCode = parts[1],
                    offerId = parts[2],
                    shopName = parts[3],
                    offerTitle = parts[4],
                    issuedAtMs = issued,
                    holdUntilMs = holdUntil,
                    isDemo = true
                )
            }

    fun encodeWaitlist(entries: List<WaitlistEntry>): String =
        entries.joinToString(RECORD_SEP) { e ->
            listOf(sanitize(e.offerId), e.position.toString(), e.joinedAtMs.toString())
                .joinToString(FIELD_SEP)
        }

    fun decodeWaitlist(raw: String?): List<WaitlistEntry> =
        raw.orEmpty()
            .split(RECORD_SEP)
            .mapNotNull { record ->
                if (record.isBlank()) return@mapNotNull null
                val parts = record.split(FIELD_SEP)
                if (parts.size < 3) return@mapNotNull null
                val pos = parts[1].toIntOrNull() ?: return@mapNotNull null
                val joined = parts[2].toLongOrNull() ?: return@mapNotNull null
                WaitlistEntry(
                    offerId = parts[0],
                    position = pos,
                    joinedAtMs = joined,
                    isDemo = true
                )
            }
}

/** Local-only SharedPreferences store. Automatically releases expired no-show tickets. */
object LocalCapacityTicketStore {
    private const val PREFS = "baios-capacity-tickets"
    private const val KEY_TICKETS = "active-tickets"
    private const val KEY_WAITLIST = "demo-waitlist"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadActiveTickets(context: Context, nowMs: Long = System.currentTimeMillis()): Pair<List<CapacityTicket>, Int> {
        val raw = prefs(context).getString(KEY_TICKETS, null)
        val decoded = CapacityTicketOps.decodeTickets(raw)
        val (active, releasedCount) = CapacityTicketOps.releaseExpiredTickets(decoded, nowMs)
        if (releasedCount > 0) {
            prefs(context).edit().putString(KEY_TICKETS, CapacityTicketOps.encodeTickets(active)).apply()
        }
        return active to releasedCount
    }

    fun claimTicket(context: Context, offer: CapacityOffer, nowMs: Long = System.currentTimeMillis()): CapacityTicket? {
        val (current, _) = loadActiveTickets(context, nowMs)
        val (updated, created) = CapacityTicketOps.claimTicket(offer, current, nowMs)
        if (created != null) {
            prefs(context).edit().putString(KEY_TICKETS, CapacityTicketOps.encodeTickets(updated)).apply()
        }
        return created
    }

    fun releaseTicket(context: Context, offerId: String): Boolean {
        val (current, _) = loadActiveTickets(context)
        val (updated, changed) = CapacityTicketOps.releaseTicket(current, offerId)
        if (changed) {
            prefs(context).edit().putString(KEY_TICKETS, CapacityTicketOps.encodeTickets(updated)).apply()
        }
        return changed
    }

    fun loadWaitlist(context: Context): List<WaitlistEntry> =
        CapacityTicketOps.decodeWaitlist(prefs(context).getString(KEY_WAITLIST, null))

    fun joinWaitlist(context: Context, offer: CapacityOffer, nowMs: Long = System.currentTimeMillis()): WaitlistEntry? {
        val (active, _) = loadActiveTickets(context, nowMs)
        val (updated, entry) = CapacityTicketOps.joinWaitlist(loadWaitlist(context), offer, active, nowMs)
        if (entry != null) {
            prefs(context).edit().putString(KEY_WAITLIST, CapacityTicketOps.encodeWaitlist(updated)).apply()
        }
        return entry
    }

    fun leaveWaitlist(context: Context, offerId: String): Boolean {
        val (updated, changed) = CapacityTicketOps.leaveWaitlist(loadWaitlist(context), offerId)
        if (changed) {
            prefs(context).edit().putString(KEY_WAITLIST, CapacityTicketOps.encodeWaitlist(updated)).apply()
        }
        return changed
    }
}
