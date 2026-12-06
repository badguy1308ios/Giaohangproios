package com.example.giaohangpro

import org.junit.Assert.*
import org.junit.Test

class OrderBackgroundTest {
    private val order = Order("YM86443", "Khách", "0900000000", "Địa chỉ", "Hàng", "0", emptyList())

    @Test fun terminalOrdersStayRedWhenReopenedAndCanReturnToTheRoute() {
        for (status in listOf("TT505", "TT515")) {
            val source = order.copy(status = status)
            val reopened = orderWithManualRedelivery(source, false)
            assertEquals("TT500", reopened.status)
            assertFalse(isTerminalOrderStatus(reopened.status))
            assertFalse(reopened.locallyDelivered)
            assertTrue(reopened.redeliveryRedBackground)
            assertEquals(orderBackgroundColor(source), orderBackgroundColor(reopened))
            assertEquals(orderBackgroundColor(source), orderBackgroundColor(
                orderWithManualRedelivery(reopened.copy(locallyDelivered = true), true)))
            assertFalse(orderWithVtmanStatus(reopened, "TT506").redeliveryRedBackground)
        }
    }

    @Test fun ordinaryRedeliveryPreservesTheExistingStatusAndData() {
        for (status in listOf("TT500", "TT506", "TT507", "TT508")) {
            val source = order.copy(status = status, locallyDelivered = true)
            assertEquals(source.copy(locallyDelivered = false), orderWithManualRedelivery(source, true))
        }
    }
}
