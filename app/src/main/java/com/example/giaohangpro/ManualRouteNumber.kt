package com.example.giaohangpro

internal object ManualRouteNumber {
    fun parse(raw: String): String? {
        val text = raw.trim().replace(',', '.')
        if (!Regex("[0-9]{1,4}(?:\\.[0-9]{1,3})?").matches(text)) return null
        val number = text.toBigDecimalOrNull() ?: return null
        if (number.signum() <= 0) return null
        return number.stripTrailingZeros().toPlainString()
    }

    fun ordered(keys: List<String>, labels: Map<String, String>): List<String> =
        keys.sortedBy { labels[it]?.toBigDecimalOrNull() ?: java.math.BigDecimal.ZERO }
}
