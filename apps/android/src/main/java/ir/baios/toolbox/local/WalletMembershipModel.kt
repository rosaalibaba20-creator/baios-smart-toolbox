package ir.baios.toolbox.local

import ir.baios.toolbox.club.ClubMembership
import ir.baios.toolbox.club.ClubOffer
import ir.baios.toolbox.rooms.AppRoom

/**
 * Pure Life-room-only view of «کیف پول و عضویت».
 * Strictly excludes any BUSINESS-room record and never exposes real payments,
 * bank cards, or real memberships.
 */
data class LifeWalletMembershipSummary(
    val memberships: List<ClubMembership>,
    val activeOffers: List<ClubOffer>,
    val totalPoints: Int,
    val membershipCount: Int,
    val offerCount: Int
)

object WalletMembershipOps {
    const val DEMO_BADGE_FA = "نمایشی"

    fun summarizeLifeRoom(
        memberships: List<ClubMembership>,
        offers: List<ClubOffer>
    ): LifeWalletMembershipSummary {
        val lifeMembers = memberships.filter { it.room == AppRoom.LIFE }
        val lifeOffers = offers.filter { it.room == AppRoom.LIFE && it.active }
        val totalPoints = lifeMembers.sumOf { it.points.coerceAtLeast(0) }
        return LifeWalletMembershipSummary(
            memberships = lifeMembers,
            activeOffers = lifeOffers,
            totalPoints = totalPoints,
            membershipCount = lifeMembers.size,
            offerCount = lifeOffers.size
        )
    }

    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun numberFa(value: Int): String = toPersianDigits(value.toString())
}
