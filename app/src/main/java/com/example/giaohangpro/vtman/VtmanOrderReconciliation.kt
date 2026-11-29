package com.example.giaohangpro.vtman

internal object VtmanOrderReconciliation {
    fun key(code: String): String = code.trim().uppercase(java.util.Locale.ROOT)

    fun missingFromQueue(queue: List<String>, existing: List<String>): List<String> {
        val queued = queue.map(::key).toSet()
        return existing.map(::key).filter { it.isNotBlank() && it !in queued }.distinct()
    }

    fun confirmsEmpty(expected: String, search: String, results: List<String>, visibleCodes: List<String>): Boolean =
        key(expected).isNotBlank() && key(search) == key(expected) && visibleCodes.isEmpty() &&
            results.none { VtmanFixedBlockParser.containsExpectedWaybill(it, expected) } &&
            results.any { it.trim().equals("không có dữ liệu", true) || it.trim().equals("không tìm thấy đơn", true) }
}
