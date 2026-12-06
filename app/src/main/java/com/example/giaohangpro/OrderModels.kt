package com.example.giaohangpro

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver

data class Order(
    val code: String,
    val customer: String,
    val phone: String,
    val address: String,
    val item: String,
    val amount: String,
    val tags: List<String>,
    val shop: String = "",
    val status: String = "TT500", // Chỉ dùng TT500, TT506, TT507, TT508, TT505 hoặc TT515.
    val latitude: String = "", // Vĩ độ điểm giao; marker chỉ hiện khi tọa độ hợp lệ.
    val longitude: String = "", // Kinh độ điểm giao; dùng cùng với latitude để dẫn đường.
    val locallyDelivered: Boolean = false, // Dấu cục bộ, được xóa khi nhập lại MVĐ; không phải trạng thái VTMan.
    val redeliveryRedBackground: Boolean = false, // Giữ nền đỏ sau khi giao lại đơn 505/515.
    val locallyRedelivering: Boolean = false, // Giao lại cục bộ, không đổi trạng thái VTMan.
    val bankPending: Boolean = false // Chỉ nút Bank hoặc xóa MVĐ mới bỏ dấu này.
)

// Mỗi khách hàng có một id ổn định để khi sửa/xóa không bị nhầm khách có cùng tên.
internal val AllowedOrderStatuses = setOf("TT500", "TT506", "TT507", "TT508", "TT505", "TT515")
private val TerminalOrderStatuses = setOf("TT505", "TT515")
internal val HighlightServiceCodes = setOf("GGDH", "GG1P", "PTTX", "GBP")

internal fun normalizeOrderStatus(raw: String): String {
    val clean = raw.trim().uppercase()
    return when {
        clean in AllowedOrderStatuses -> clean
        else -> "TT500"
    }
}

internal fun isTerminalOrderStatus(status: String): Boolean =
    normalizeOrderStatus(status) in TerminalOrderStatuses

internal fun orderStatusColor(status: String): Color = when (normalizeOrderStatus(status)) {
    "TT500" -> Color(0xFF1976D2)
    "TT506", "TT507", "TT508" -> Color(0xFFF57C00)
    "TT505", "TT515" -> Color(0xFFD32F2F)
    else -> Color(0xFF1976D2)
}

internal fun orderBackgroundColor(order: Order): Color =
    orderStatusColor(if (order.redeliveryRedBackground) "TT505" else order.status)
        .copy(alpha = 0.12f).compositeOver(Color.White)

// A terminal VTMan status excludes the stop only until the user explicitly reopens it.
internal fun isOrderAwaitingRedelivery(order: Order): Boolean =
    isTerminalOrderStatus(order.status) && !order.locallyRedelivering

internal fun orderWithManualRedelivery(order: Order): Order = order.copy(
    locallyDelivered = false,
    locallyRedelivering = order.locallyRedelivering || isTerminalOrderStatus(order.status)
)
