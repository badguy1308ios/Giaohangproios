package com.example.giaohangpro.vtman

import org.junit.Assert.*
import org.junit.After
import org.junit.Test

class VtmanManualImportTest {
    private val queue = VtmanQueueController
    private fun record(code: String) = VtmanOrderRecord(code, shop = "Shop", phone = "0900000000",
        customer = "Khách", address = "Địa chỉ", goods = "Hàng", status = "TT500", cod = "0đ")
    private fun complete(code: String) {
        assertTrue(queue.stage(record(code)))
        assertNotNull(queue.finalizeCurrent())
    }
    @After fun cleanup() { queue.load(emptyList()) }

    @Test fun manualScreenDoesNotConsumePreviousAutoResults() {
        queue.load(listOf("YM86443"))
        complete("YM86443")
        assertEquals(1, queue.records().size)
        assertTrue(queue.manualRecords().isEmpty())
        queue.loadManual(listOf("YM86444"))
        complete("YM86444")
        assertEquals(listOf("YM86444"), queue.manualRecords().map { it.waybill })
    }

    @Test fun consumedResultsCannotRestoreDeletedOrdersOnScreenReentry() {
        queue.loadManual(listOf("YM86443", "YM86444"))
        complete("YM86443")
        val imported = queue.manualRecords()
        queue.acknowledgeManualRecords(imported)
        assertTrue(queue.manualRecords().isEmpty())
        complete("YM86444")
        assertEquals(listOf("YM86444"), queue.manualRecords().map { it.waybill })
        assertEquals(2, queue.records().size) // Existing Auto Export result API is unchanged.
    }

    @Test fun existingWaybillsCannotBeOverwrittenByManualImport() {
        val records = listOf(record("ym86443"), record("YM86444"), record("ym86444"))
        assertEquals(listOf("YM86444"), VtmanManualImport.newRecords(records, listOf(" YM86443 ")).map { it.waybill })
    }

    @Test fun newAutoSessionDoesNotInheritManualPendingRecords() {
        queue.loadManual(listOf("YM86443"))
        queue.prepareAutoExport(1)
        queue.load(listOf("YM86443"), preserveAutoLog = true)
        complete("YM86443")
        assertEquals(1, queue.records().size)
        assertTrue(queue.manualRecords().isEmpty())
    }
}
