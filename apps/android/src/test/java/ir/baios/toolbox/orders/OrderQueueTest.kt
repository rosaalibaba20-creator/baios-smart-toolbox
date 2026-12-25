package ir.baios.toolbox.orders

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OrderQueueTest {
    @Test
    fun seedOrdersCoverAllThreeStatusesWithDemoLabel() {
        val seeds = OrderQueueDemoCatalog.seedOrders
        assertTrue(seeds.size >= 3)
        val statuses = seeds.map { it.status }.toSet()
        assertEquals(
            setOf(OrderStatus.PREPARING, OrderStatus.READY, OrderStatus.DELIVERED),
            statuses
        )
        seeds.forEach { order ->
            assertTrue("Order ${order.id} must be demo", order.isDemo)
            assertTrue("Order ${order.id} shopName non-blank", order.shopName.isNotBlank())
            assertTrue("Order ${order.id} queueCode non-blank", order.queueCode.isNotBlank())
            assertTrue(
                "Order ${order.id} itemSummary must mention نمایشی",
                order.itemSummary.contains(ORDER_QUEUE_DEMO_LABEL)
            )
            assertTrue(
                "Order ${order.id} note must mention نمایشی",
                order.note.contains(ORDER_QUEUE_DEMO_LABEL)
            )
        }
        val ids = seeds.map { it.id }
        assertEquals("Order IDs must be unique", ids.size, ids.toSet().size)
    }

    @Test
    fun filterOrdersByStatusReturnsExpectedItems() {
        val seeds = OrderQueueDemoCatalog.seedOrders
        assertEquals(seeds.size, OrderQueueOps.filterOrders(seeds, ORDER_FILTER_ALL).size)

        val preparing = OrderQueueOps.filterOrders(seeds, OrderStatus.PREPARING.labelFa)
        assertTrue(preparing.isNotEmpty())
        assertTrue(preparing.all { it.status == OrderStatus.PREPARING })

        val ready = OrderQueueOps.filterOrders(seeds, OrderStatus.READY.labelFa)
        assertTrue(ready.isNotEmpty())
        assertTrue(ready.all { it.status == OrderStatus.READY })

        val delivered = OrderQueueOps.filterOrders(seeds, OrderStatus.DELIVERED.labelFa)
        assertTrue(delivered.isNotEmpty())
        assertTrue(delivered.all { it.status == OrderStatus.DELIVERED })
    }

    @Test
    fun createLocalOrderValidatesInputAndMarksDemo() {
        val (_, blankShop) = OrderQueueOps.createLocalOrder(emptyList(), "   ", "نان بربری", 120)
        assertNull(blankShop)

        val (_, blankItem) = OrderQueueOps.createLocalOrder(emptyList(), "نانوایی نمونه سنگک", " ", 120)
        assertNull(blankItem)

        val (updated, created) = OrderQueueOps.createLocalOrder(
            emptyList(),
            "نانوایی نمونه سنگک",
            "یک عدد نان بربری",
            120
        )
        assertNotNull(created)
        assertEquals(1, updated.size)
        assertEquals(OrderStatus.PREPARING, created!!.status)
        assertEquals("۱۲۰", created.queueCode)
        assertTrue(created.isDemo)
        assertTrue(created.isUserCreated)
        assertTrue(created.itemSummary.contains(ORDER_QUEUE_DEMO_LABEL))
    }

    @Test
    fun cancelOrderWorksForActiveAndRefusesDeliveredOrUnknown() {
        val (created, newOrder) = OrderQueueOps.createLocalOrder(
            emptyList(),
            "کافه نمونه سرو",
            "چای دارچین",
            121
        )
        assertNotNull(newOrder)

        // Cancel user-created order
        val (afterLocalCancel, cancelledSeeds1, okLocal) = OrderQueueOps.cancelOrder(
            created,
            emptySet(),
            newOrder!!.id
        )
        assertTrue(okLocal)
        assertTrue(afterLocalCancel.isEmpty())
        assertTrue(cancelledSeeds1.isEmpty())

        // Cancel active seed order (PREPARING)
        val (_, cancelledSeeds2, okSeed) = OrderQueueOps.cancelOrder(
            emptyList(),
            emptySet(),
            "ord-bakery-104"
        )
        assertTrue(okSeed)
        assertEquals(setOf("ord-bakery-104"), cancelledSeeds2)

        // Cannot cancel DELIVERED seed order
        val (_, _, okDelivered) = OrderQueueOps.cancelOrder(
            emptyList(),
            emptySet(),
            "ord-fruit-096"
        )
        assertFalse(okDelivered)

        // Cannot cancel unknown order
        val (_, _, okUnknown) = OrderQueueOps.cancelOrder(
            emptyList(),
            emptySet(),
            "unknown-order"
        )
        assertFalse(okUnknown)

        val merged = OrderQueueOps.mergeOrders(
            OrderQueueDemoCatalog.seedOrders,
            emptyList(),
            cancelledSeeds2
        )
        assertTrue(merged.none { it.id == "ord-bakery-104" })
    }

    @Test
    fun encodeAndDecodeOrdersPreserveSpecialCharacters() {
        val (_, order) = OrderQueueOps.createLocalOrder(
            emptyList(),
            "مغازه نمونه | ویژه",
            "بسته چای \\ سبزی",
            125
        )
        assertNotNull(order)
        val encoded = OrderQueueOps.encodeOrders(listOf(order!!))
        val decoded = OrderQueueOps.decodeOrders(encoded)
        assertEquals(1, decoded.size)
        assertEquals(order.id, decoded[0].id)
        assertEquals(order.shopName, decoded[0].shopName)
        assertEquals(order.itemSummary, decoded[0].itemSummary)
        assertEquals(order.status, decoded[0].status)
        assertEquals(order.queueCode, decoded[0].queueCode)
    }
}
