package com.example.giaohangpro

import org.junit.Assert.*
import org.junit.Test

class OrderStatusSyncTest {
    private val order = Order("YM86443", "Khách", "0900000000", "Địa chỉ", "Hàng", "123đ", listOf("COD"),
        status = "TT505", latitude = "10.1", longitude = "106.2", locallyDelivered = true)

    @Test fun activeStatusesReopenOnlyTheMatchingOrderAndPreserveItsData() {
        for (status in listOf("TT500", "TT506", "TT507", "TT508")) {
            assertEquals(order.copy(status = status, locallyDelivered = false), orderWithVtmanStatus(order, status))
        }
    }

    @Test fun terminalStatusesAreCopiedWithoutReopening() {
        for (status in listOf("TT505", "TT515")) {
            assertEquals(order.copy(status = status), orderWithVtmanStatus(order, status))
            val active = order.copy(locallyDelivered = false)
            assertEquals(active.copy(status = status), orderWithVtmanStatus(active, status))
        }
        assertEquals(order, orderWithVtmanStatus(order, ""))
    }
}
