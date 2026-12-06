package com.example.giaohangpro

import org.junit.Assert.*
import org.junit.Test

class OrderBackgroundTest {
    private val order = Order("YM86443", "Khách", "0900000000", "Địa chỉ", "Hàng", "0", emptyList())

    @Test fun terminalOrdersStayRedWhenReopenedAndCanReturnToTheRoute() {
        for (status in listOf("TT505", "TT515")) {
            val source = order.copy(status = status)
            val reopened = orderWithManualRedelivery(source)
            assertEquals(status, reopened.status)
            assertTrue(isTerminalOrderStatus(reopened.status))
            assertFalse(isOrderAwaitingRedelivery(reopened))
            assertTrue(isOrderAwaitingRedelivery(source))
            assertFalse(reopened.locallyDelivered)
            assertTrue(reopened.locallyRedelivering)
            assertEquals(orderBackgroundColor(source), orderBackgroundColor(reopened))
            assertEquals(orderBackgroundColor(source), orderBackgroundColor(
                orderWithManualRedelivery(reopened.copy(locallyDelivered = true))))
            assertFalse(orderWithVtmanStatus(reopened, "TT506").locallyRedelivering)
            assertTrue(isOrderAwaitingRedelivery(orderWithVtmanStatus(reopened, status)))
            val deliveredAgain = reopened.copy(locallyDelivered = true)
            assertEquals(status, orderWithManualRedelivery(deliveredAgain).status)
            assertEquals(orderWithManualRedelivery(deliveredAgain), orderWithManualRedelivery(reopened))
            val active = order.copy(code = "OTHER", status = "TT500")
            assertEquals(2, buildDeliveryGroups(listOf(source, active), emptyList()).size)
            assertEquals(1, buildDeliveryGroups(listOf(reopened, active), emptyList()).size)
        }
    }

    @Test fun ordinaryRedeliveryPreservesTheExistingStatusAndData() {
        for (status in listOf("TT500", "TT506", "TT507", "TT508")) {
            val source = order.copy(status = status, locallyDelivered = true)
            assertEquals(source.copy(locallyDelivered = false), orderWithManualRedelivery(source))
        }
    }
}
