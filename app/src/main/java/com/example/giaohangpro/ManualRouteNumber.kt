package com.example.giaohangpro

internal object ManualRouteNumber {
    // STT is a main number plus an optional sub-number, not a decimal fraction.
    val comparator: Comparator<String> = compareBy<String> { it.substringBefore('.').toInt() }
        .thenBy { it.substringAfter('.', "").toIntOrNull() ?: -1 }

    fun parse(raw: String): String? {
        val text = raw.trim().replace(',', '.')
        if (!Regex("[0-9]{1,4}(?:\\.[0-9]{1,3})?").matches(text)) return null
        val main = text.substringBefore('.').toInt()
        val sub = text.substringAfter('.', "").toIntOrNull()
        if (main == 0 && (sub == null || sub == 0)) return null
        return if (sub == null) main.toString() else "$main.$sub"
    }

    fun ordered(keys: List<String>, labels: Map<String, String>): List<String> =
        keys.sortedWith { a, b -> comparator.compare(labels[a] ?: "0", labels[b] ?: "0") }
}
