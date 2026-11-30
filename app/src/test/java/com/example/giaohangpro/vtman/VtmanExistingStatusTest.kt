package com.example.giaohangpro.vtman

import org.junit.Assert.*
import org.junit.Test

class VtmanExistingStatusTest {
    @Test fun readsStatusFromMatchingHeaderWithoutRequiringCustomerFieldsOrPhone() {
        for (code in listOf("500", "505", "506", "507", "508", "515")) {
            val nodes = listOf(
                VtmanElement(-1, 0, 0, 600, 1000),
                VtmanElement(0, 20, 100, 250, 140, "YM86443"),
                VtmanElement(0, 260, 100, 350, 140, "TT $code"),
                VtmanElement(0, 260, 300, 350, 340, "TT505")
            )
            assertEquals("TT$code", VtmanIconBlockParser.readStatus(nodes, "YM86443"))
            assertNull(VtmanIconBlockParser.readStatus(nodes, "YM86444"))
            assertNull(VtmanIconBlockParser.readStatus(nodes.filterNot { it.text == "TT $code" }, "YM86443"))
        }
    }

    @Test fun statusUpdateSurvivesNewQueueUntilAcknowledged() {
        val queue = VtmanQueueController
        queue.acknowledgeOrderStatuses(queue.pendingOrderStatuses())
        queue.load(listOf("YM86443"))
        queue.requestDataExport(listOf("YM86443"))
        queue.skipExisting("TT508")
        assertTrue(queue.records().isEmpty())
        queue.load(emptyList())
        assertEquals(mapOf("YM86443" to "TT508"), queue.pendingOrderStatuses())
        queue.acknowledgeOrderStatuses(queue.pendingOrderStatuses())
        assertTrue(queue.pendingOrderStatuses().isEmpty())
    }
}
