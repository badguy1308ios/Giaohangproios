package com.example.giaohangpro.vtman

internal object VtmanManualImport {
    fun newRecords(records: List<VtmanOrderRecord>, existingCodes: List<String>): List<VtmanOrderRecord> {
        val seen = existingCodes.map(VtmanOrderReconciliation::key).toMutableSet()
        return records.filter {
            val key = VtmanOrderReconciliation.key(it.waybill)
            key.isNotBlank() && seen.add(key)
        }
    }
}
