package ir.baios.toolbox.cafe

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CafeMenuTest {
    @Test
    fun catalogHasSixDemoItemsAndEightTables() {
        assertEquals(6, CafeDemoCatalog.items.size)
        assertEquals((1..8).toList(), CafeDemoCatalog.tables)
        assertTrue(CafeDemoCatalog.items.all { it.priceToman > 0 })
    }

    @Test
    fun filterByCategoryAndPersianQuery() {
        assertEquals(2, CafeDemoCatalog.filter("نوشیدنی سرد", "").size)
        assertEquals(listOf("cheesecake"), CafeDemoCatalog.filter("همه", "چیزکیک").map { it.id })
        assertTrue(CafeDemoCatalog.filter("همه", "وجود ندارد").isEmpty())
    }

    @Test
    fun cartAddRemoveAndTotal() {
        var cart = emptyMap<String, Int>()
        cart = CafeCartOps.add(cart, "latte", emptySet())
        cart = CafeCartOps.add(cart, "latte", emptySet())
        cart = CafeCartOps.add(cart, "croissant", emptySet())
        assertEquals(3, CafeCartOps.totalCount(cart))
        assertEquals(145_000 * 2 + 95_000, CafeCartOps.totalToman(cart))
        cart = CafeCartOps.removeOne(cart, "latte")
        assertEquals(1, cart["latte"])
        cart = CafeCartOps.removeOne(cart, "latte")
        assertNull(cart["latte"])
    }

    @Test
    fun unavailableOrUnknownItemCannotBeAdded() {
        val cart = CafeCartOps.add(emptyMap(), "burger", setOf("burger"))
        assertTrue(cart.isEmpty())
        assertTrue(CafeCartOps.add(emptyMap(), "unknown", emptySet()).isEmpty())
    }

    @Test
    fun orderKeepsTableLinesAndStatusFlow() {
        val cart = mapOf("iced-latte" to 2, "cheesecake" to 1)
        val order = CafeCartOps.toOrder(7, 5, cart)!!
        assertEquals(5, order.table)
        assertEquals(165_000 * 2 + 185_000, order.totalToman)
        assertEquals(CafeOrderStatus.RECEIVED, order.status)
        assertEquals(CafeOrderStatus.PREPARING, order.status.next())
        assertEquals(CafeOrderStatus.DONE, CafeOrderStatus.READY.next())
        assertEquals(CafeOrderStatus.DONE, CafeOrderStatus.DONE.next())
        assertNull(CafeCartOps.toOrder(8, 5, emptyMap()))
        assertNull(CafeCartOps.toOrder(8, 99, cart))
    }

    @Test
    fun priceIsGroupedInPersian() {
        assertEquals("145٬000 تومان", cafePriceFa(145_000))
    }
}
