package com.example.giaohangpro

import org.junit.Assert.*
import org.junit.Test

class SearchMatchingTest {
    @Test fun fullStreetQueryMatchesOnlyTheStoredStreet() {
        val streets = listOf("Đường số 1", "Đường số 10", "Đường số 11", "Đường số 12", "Đường số 1A")
        for (query in listOf("đường số 1", "DUONG SO 1", " Đường   số 1 ")) {
            val exact = exactCustomerStreetQuery(query, streets)
            assertEquals("duong so 1", exact)
            assertEquals(listOf("Đường số 1"), streets.filter { normalizeCustomerSearch(it) == exact })
        }
        assertEquals("duong so 2", exactCustomerStreetQuery("Đường số 2", streets))
        assertEquals("d1", exactCustomerStreetQuery("D1", listOf("D1", "D10")))
    }

    @Test fun ordinaryNamePhoneAndAddressQueriesKeepGeneralSearch() {
        val streets = listOf("Đường số 1", "Đường số 10")
        for (query in listOf("", "Phước", "0901234567", "Lộc An", "12 đường số 1", "Đường")) {
            assertNull(query, exactCustomerStreetQuery(query, streets))
        }
    }

    @Test fun findsVietnameseNamesWithoutAccentsAndByPartialName() {
        val name = normalizeCustomerSearch("Phan Phước")
        for (query in listOf("phan phuoc", "phuoc", "phan", " PHAN   PHƯỚC ")) {
            assertTrue(query, name.contains(normalizeCustomerSearch(query)))
        }
        assertTrue(normalizeCustomerSearch("Đặng ĐỨC").contains(normalizeCustomerSearch("dang duc")))
        assertEquals(normalizeCustomerSearch("Phước"), normalizeCustomerSearch("Phu\u031bo\u031b\u0301c"))
        assertFalse(name.contains(normalizeCustomerSearch("Nguyễn")))
    }

    @Test fun matchesCodWithCommonCurrencyFormats() {
        for (amount in listOf("234000", "234.000", "234,000 đ", "234 000 VND")) {
            for (query in listOf("234000", "234.000", "234,000", "234 000", "234000đ", "234")) {
                assertTrue("$amount / $query", matchesCodSearch(amount, query))
            }
        }
        assertTrue(matchesCodSearch("0 đ", "0"))
        assertFalse(matchesCodSearch("234000", "235000"))
    }

    @Test fun textCodesAndEmptyQueriesDoNotMatchCodAccidentally() {
        for (query in listOf("", " ", ".,", "đ", "TT500", "TP234000", "Phan 234")) {
            assertFalse(query, matchesCodSearch("234000", query))
        }
        assertFalse(matchesCodSearch("", "0"))
    }
}
