package com.example.giaohangpro

import org.junit.Assert.*
import org.junit.Test

class OrderFilterBankTest {
    private val order = Order("A", "Khách", "0901234567", "Đường 1", "Hàng", "100000đ", emptyList())


    @Test fun deliveredFilterRequiresBothAllowedStatusAndDeliveredFlag() {
        val deliveredStatuses = setOf("TT500", "TT506", "TT507", "TT508")
        for (status in AllowedOrderStatuses) {
            val notDelivered = order.copy(status = status, locallyDelivered = false)
            assertFalse("Chưa giao không được vào Đã giao: $status", OrderFilter.DELIVERED.matches(notDelivered))
            assertTrue("Đơn chưa giao vẫn ở Chưa giao: $status", OrderFilter.PENDING.matches(notDelivered))

            val delivered = order.copy(status = status, locallyDelivered = true)
            assertEquals(status in deliveredStatuses, OrderFilter.DELIVERED.matches(delivered))
        }
    }

    @Test fun bankTogglePreservesEveryVtmanStatusAndOnlySecondTapClearsIt() {
        for (status in AllowedOrderStatuses) {
            val source = order.copy(status = status)
            val bank = orderWithBankToggled(source)
            assertEquals(source.copy(bankPending = true, locallyDelivered = true), bank)
            assertFalse(OrderFilter.PENDING.matches(bank))
            assertEquals(status in setOf("TT500", "TT506", "TT507", "TT508"), OrderFilter.DELIVERED.matches(bank))
            assertTrue(OrderFilter.BANK.matches(bank))
            assertEquals(isTerminalOrderStatus(status), OrderFilter.TERMINAL.matches(bank))
            val settled = orderWithBankToggled(bank)
            assertEquals(source.copy(locallyDelivered = true), settled)
            assertFalse(OrderFilter.BANK.matches(settled))
            assertEquals(status in setOf("TT500", "TT506", "TT507", "TT508"), OrderFilter.DELIVERED.matches(settled))
        }
    }

    @Test fun redeliveryAndEveryImportedStatusKeepBankUntilTheUserClearsIt() {
        val bank = orderWithBankToggled(order.copy(status = "TT515"))
        val redelivery = orderWithManualRedelivery(bank)
        assertTrue(redelivery.bankPending)
        assertEquals("TT515", redelivery.status)
        assertTrue(OrderFilter.PENDING.matches(redelivery))
        for (status in AllowedOrderStatuses) {
            val synced = orderWithVtmanStatus(redelivery, status)
            assertEquals(status, synced.status)
            assertTrue(synced.bankPending)
            assertEquals(status in setOf("TT500", "TT506", "TT507", "TT508"), OrderFilter.DELIVERED.matches(synced))
            assertEquals(!synced.locallyDelivered && !isOrderAwaitingRedelivery(synced), OrderFilter.PENDING.matches(synced))
            val incoming = order.copy(status = status, item = "Dữ liệu mới")
            val reloaded = preserveBankOnImport(incoming, bank)
            assertTrue(reloaded.bankPending)
            assertTrue(reloaded.locallyDelivered)
            assertEquals(incoming.item, reloaded.item)
            assertEquals(status, reloaded.status)
        }
    }

    @Test fun pendingFilterIncludesReopenedTerminalOrdersButNotUnopenedOrBank() {
        for (status in listOf("TT505", "TT515")) {
            val source = order.copy(status = status)
            assertFalse(OrderFilter.PENDING.matches(source))
            val reopened = orderWithManualRedelivery(source)
            assertTrue(OrderFilter.PENDING.matches(reopened))
            assertTrue(OrderFilter.TERMINAL.matches(reopened))
            assertFalse(OrderFilter.PENDING.matches(orderWithBankToggled(reopened)))
        }
    }

    @Test fun partialBankKeepsCustomerGroupPositionAndFiltersOnlyMatchingWaybills() {
        val nextCustomer = order.copy(code = "C", phone = "0909876543")
        val second = order.copy(code = "B", amount = "50000đ")
        val source = listOf(order, second, nextCustomer)
        val before = buildDeliveryGroups(source, emptyList(), splitByDeliveryState = false)
        val bank = orderWithBankToggled(order)
        val after = buildDeliveryGroups(listOf(bank, second, nextCustomer), emptyList(), splitByDeliveryState = false)
        assertEquals(before.map { it.key }, after.map { it.key })
        assertEquals(before.map { it.orders.map(Order::code) }, after.map { it.orders.map(Order::code) })
        assertEquals(listOf("A"), filterDeliveryGroups(after, OrderFilter.BANK).flatMap { it.orders }.map { it.code })
        assertEquals(listOf("B", "C"), filterDeliveryGroups(after, OrderFilter.PENDING).flatMap { it.orders }.map { it.code })
        assertEquals(listOf("50000đ"), filterDeliveryGroups(after, OrderFilter.PENDING).first().orders.map { it.amount })
        assertEquals(after, filterDeliveryGroups(after, OrderFilter.ALL))
        // A newly imported waybill for the same customer does not inherit Bank.
        val added = order.copy(code = "NEW")
        assertTrue(OrderFilter.PENDING.matches(added))
        assertFalse(added.bankPending)
        // Deleting the record removes its Bank flag; importing it fresh starts unmarked.
        val deleted = listOf(bank, second).filterNot { it.code == bank.code } + order
        assertTrue(deleted.none { it.bankPending })
    }

    @Test fun mapGroupingIncludesBankOrderAfterManualRedeliveryWithoutClearingBank() {
        val bank = orderWithManualRedelivery(orderWithBankToggled(order))
        val pending = order.copy(code = "B")
        val groups = buildDeliveryGroups(listOf(bank, pending), emptyList())
        val routeOrders = groups.filterNot { g -> g.orders.all(::isOrderDelivered) }.flatMap { it.orders }
        assertEquals(listOf("A", "B"), routeOrders.map { it.code })
        assertTrue(routeOrders.first { it.code == "A" }.bankPending)
        assertFalse(routeOrders.first { it.code == "A" }.locallyDelivered)
    }
}
