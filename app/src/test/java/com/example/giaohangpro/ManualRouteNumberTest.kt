package com.example.giaohangpro

import org.junit.Assert.*
import org.junit.Test

class ManualRouteNumberTest {
    @Test fun acceptsManualSubNumbersAndDecimalKeyboardComma() {
        listOf("3.1", "2.2", "5.3", "6.4").forEach { assertEquals(it, ManualRouteNumber.parse(it)) }
        assertEquals("3.1", ManualRouteNumber.parse("3,1"))
        assertEquals("3.0", ManualRouteNumber.parse("03.000"))
        assertEquals("3.10", ManualRouteNumber.parse("3.10"))
        assertEquals("3.100", ManualRouteNumber.parse("3.100"))
        assertNotEquals(ManualRouteNumber.parse("3.1"), ManualRouteNumber.parse("3.10"))
        assertEquals("3.10", ManualRouteNumber.parse(ManualRouteNumber.parse("3.10")!!))
        listOf("", "0", "-1", "3..1", "3.", "1e2", "NaN", "3.1234").forEach {
            assertNull(it, ManualRouteNumber.parse(it))
        }
    }

    @Test fun subNumbersSortAsIntegersWithinTheirMainNumber() {
        val expected = listOf("2.12", "3", "3.1", "3.2", "3.9", "3.10", "3.11", "3.12", "3.100", "4", "10")
        val labels = expected.reversed().associateWith { it }
        assertEquals(expected, ManualRouteNumber.ordered(labels.keys.toList(), labels))
        assertEquals("3.2", listOf("3.10", "3.9", "3.2").minWithOrNull(ManualRouteNumber.comparator))
    }

    @Test fun manualLabelsDoNotChangeMarkerIdentityOrCoordinatesAndAutomaticNumbersStayInteger() {
        val order = Order("YM86443", "Khách", "0900000000", "Địa chỉ", "Hàng", "0", emptyList(),
            latitude = "10.1", longitude = "106.2")
        fun marker(labels: Map<String, String>) = buildMapOrderMarkers(listOf(order), MapPoint(0.0, 0.0),
            true, mapOf(order.code to 4), labels).single()
        val automatic = marker(emptyMap())
        val manual = marker(mapOf(order.code to "3.1"))
        assertEquals("4", automatic.label)
        assertEquals("3.1", manual.label)
        assertEquals(automatic.number, manual.number)
        assertEquals(automatic.point, manual.point)
        assertEquals(automatic.order, manual.order)
        assertEquals(automatic.showNumber, manual.showNumber)
    }
}
