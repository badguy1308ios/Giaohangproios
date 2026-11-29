package com.example.giaohangpro.vtman

import org.junit.Assert.*
import org.junit.Test

class VtmanOrderReconciliationTest {
    @Test fun existingOrdersAreNotExportedAndOnlyExplicitAbsenceIsRemoved() {
        val queue = VtmanQueueController
        queue.acknowledgeMissingOrders(queue.pendingMissingOrders())
        queue.load(listOf("YM86443", "YM86444"))
        assertTrue(queue.requestDataExport(listOf("YM86443", "YM86445")))
        assertTrue(queue.currentAlreadyExists())
        queue.skipExisting()
        assertTrue(queue.records().isEmpty())
        assertEquals("YM86444", queue.nextWaybill())
        assertFalse(queue.currentAlreadyExists())
        queue.skipCurrentByUser()
        assertTrue(queue.pendingMissingOrders().isEmpty())
        assertEquals("YM86445", queue.nextWaybill())
        queue.skipNoData()
        assertEquals(setOf("YM86445"), queue.pendingMissingOrders())
        assertNull(queue.nextWaybill())
        // A new list must not erase a deletion waiting to be committed by the app.
        queue.load(listOf("YM86446"))
        assertEquals(setOf("YM86445"), queue.pendingMissingOrders())
        queue.acknowledgeMissingOrders(setOf("YM86445"))
        assertTrue(queue.pendingMissingOrders().isEmpty())
        queue.load(emptyList())
    }

    @Test fun existingOrdersAbsentFromCsvAreCheckedNotDeletedByAbsence() {
        assertEquals(listOf("YM86444"), VtmanOrderReconciliation.missingFromQueue(
            listOf("YM86443"), listOf(" ym86443 ", "YM86444", "ym86444", "")
        ))
    }

    @Test fun explicitEmptyMustBelongToTheSearchedWaybill() {
        assertTrue(VtmanOrderReconciliation.confirmsEmpty("YM86443", "YM86443", listOf("Không có dữ liệu"), emptyList()))
        assertFalse(VtmanOrderReconciliation.confirmsEmpty("YM86443", "YM86444", listOf("Không có dữ liệu"), emptyList()))
        assertFalse(VtmanOrderReconciliation.confirmsEmpty("YM86443", "YM86443", emptyList(), emptyList()))
        assertFalse(VtmanOrderReconciliation.confirmsEmpty("YM86443", "YM86443", listOf("Đang tải"), emptyList()))
    }

    @Test fun visibleOrStaleCardsCannotConfirmDeletion() {
        assertFalse(VtmanOrderReconciliation.confirmsEmpty("YM86443", "YM86443", listOf("Không có dữ liệu", "YM86443 TT500"), emptyList()))
        assertFalse(VtmanOrderReconciliation.confirmsEmpty("YM86443", "YM86443", listOf("Không có dữ liệu"), listOf("YM86444")))
    }
}
