package ir.baios.toolbox.deposit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DepositReceiptTest {
    @Test
    fun starterReceiptsCoverAllStatusesAndAreClearlyDemo() {
        val starters = DepositReceiptDemoSeed.startersFor("1405/10/07")
        assertEquals(3, starters.size)
        starters.forEach {
            assertTrue(it.isDemo)
            assertTrue(it.description.contains(RECEIPT_DEMO_LABEL))
            assertTrue(it.decisionHistory.isNotEmpty())
        }
        assertTrue(starters.any { it.status == ReceiptStatus.PENDING })
        assertTrue(starters.any { it.status == ReceiptStatus.APPROVED })
        assertTrue(starters.any { it.status == ReceiptStatus.REJECTED })
    }

    @Test
    fun addOwnerApproveRejectEditDeleteAndHistoryWorkCleanly() {
        assertNull(DepositReceiptOps.addReceipt(emptyList(), "0", "1405/10/07", "توضیح").second)
        assertNull(DepositReceiptOps.addReceipt(emptyList(), "1000", "1405/13/01", "توضیح").second)
        assertNull(DepositReceiptOps.addReceipt(emptyList(), "1000", "1405/10/07", "   ").second)

        val (afterAdd, created) = DepositReceiptOps.addReceipt(
            emptyList(), "۱٬۲۰۰٬۰۰۰", "1405-10-07", "رسید بسته نمونه", ReceiptStatus.PENDING, id = "d1"
        )
        assertNotNull(created)
        assertFalse(created!!.isDemo)
        assertEquals(1, created.decisionHistory.size)

        // Cannot record PENDING as an owner approval/rejection decision.
        assertFalse(
            DepositReceiptOps.applyOwnerDecision(afterAdd, "d1", ReceiptStatus.PENDING, "1405/10/07").second
        )

        val (afterApprove, approved) = DepositReceiptOps.applyOwnerDecision(
            afterAdd, "d1", ReceiptStatus.APPROVED, "1405/10/08", "مطابقت داشت"
        )
        assertTrue(approved)
        val approvedItem = afterApprove.single()
        assertEquals(ReceiptStatus.APPROVED, approvedItem.status)
        assertEquals(2, approvedItem.decisionHistory.size)
        assertTrue(approvedItem.decisionHistory.last().contains("تأییدشده"))
        assertTrue(approvedItem.decisionHistory.last().contains("مطابقت داشت"))

        val (afterReject, rejected) = DepositReceiptOps.applyOwnerDecision(
            afterApprove, "d1", ReceiptStatus.REJECTED, "1405/10/09", "نیاز به بررسی"
        )
        assertTrue(rejected)
        assertEquals(3, afterReject.single().decisionHistory.size)
        assertEquals(1_200_000L, DepositReceiptOps.totalAmountFor(afterReject, ReceiptStatus.REJECTED))

        val (afterEdit, edited) = DepositReceiptOps.updateReceipt(
            afterReject, "d1", "1500000", "1405/10/07", "ویرایش‌شده", ReceiptStatus.APPROVED, "1405/10/10"
        )
        assertTrue(edited)
        assertEquals(4, afterEdit.single().decisionHistory.size)
        assertEquals(1_500_000L, afterEdit.single().amountToman)

        val (afterDelete, deleted) = DepositReceiptOps.removeReceipt(afterEdit, "d1")
        assertTrue(deleted)
        assertTrue(afterDelete.isEmpty())
    }

    @Test
    fun codecPreservesAuditHistoryAndHandlesSpecialChars() {
        val sample = listOf(
            DepositReceipt(
                id = "r1",
                amountToman = 500_000L,
                jalaliDate = "۱۴۰۵/۱۰/۰۷",
                description = "توضیح\tنمونه",
                status = ReceiptStatus.APPROVED,
                decisionHistory = listOf("ثبت اول", "تأیید لمسی مالک\\۱"),
                isDemo = false
            )
        )
        val decoded = DepositReceiptOps.decodeReceipts(DepositReceiptOps.encodeReceipts(sample))
        assertEquals(1, decoded.size)
        assertEquals("توضیح نمونه", decoded[0].description)
        assertEquals(listOf("ثبت اول", "تأیید لمسی مالک\\۱"), decoded[0].decisionHistory)
        assertEquals(ReceiptStatus.APPROVED, decoded[0].status)
    }
}
