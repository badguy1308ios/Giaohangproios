package com.example.giaohangpro

import org.junit.Assert.*
import org.junit.Test

class ManualRouteNumberTest {
    @Test fun acceptsManualFractionalNumbersAndDecimalKeyboardComma() {
        listOf("3.1", "2.2", "5.3", "6.4").forEach { assertEquals(it, ManualRouteNumber.parse(it)) }
        assertEquals("3.1", ManualRouteNumber.parse("3,1"))
        assertEquals("3", ManualRouteNumber.parse("03.000"))
        listOf("", "0", "-1", "3..1", "3.", "1e2", "NaN", "3.1234").forEach {
            assertNull(it, ManualRouteNumber.parse(it))
        }
    }

    @Test fun fractionalStopsSortBetweenIntegersNumerically() {
        val labels = mapOf("ten" to "10", "four" to "4", "threeTwo" to "3.2",
            "three" to "3", "threeOne" to "3.1")
        assertEquals(listOf("three", "threeOne", "threeTwo", "four", "ten"),
            ManualRouteNumber.ordered(labels.keys.toList(), labels))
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
