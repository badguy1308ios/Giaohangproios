package com.example.giaohangpro

// Chỉ trạng thái giao cục bộ quyết định đơn đã giao; Bank là cờ độc lập và phải được giữ khi mở giao lại.
internal fun isOrderDelivered(order: Order): Boolean = order.locallyDelivered

internal enum class OrderFilter(val label: String) {
    PENDING("Chưa giao"), DELIVERED("Đã giao"), TERMINAL("505 & 515"), BANK("Bank"), ALL("Toàn bộ");

    fun matches(order: Order): Boolean = when (this) {
        PENDING -> !isOrderDelivered(order) && !isOrderAwaitingRedelivery(order)
        // Chỉ lọc Đã giao khi vừa đúng mã trạng thái, vừa được đánh dấu đã giao thực tế.
        DELIVERED -> isOrderDelivered(order) && normalizeOrderStatus(order.status) in setOf("TT500", "TT506", "TT507", "TT508")
        TERMINAL -> isTerminalOrderStatus(order.status)
        BANK -> order.bankPending
        ALL -> true
    }
}

internal fun orderWithBankToggled(order: Order): Order =
    if (order.bankPending) order.copy(bankPending = false)
    else order.copy(bankPending = true, locallyDelivered = true)

// Reloading an existing waybill must never clear the user's pending payment mark.
internal fun preserveBankOnImport(incoming: Order, existing: Order): Order =
    incoming.copy(bankPending = existing.bankPending,
        locallyDelivered = incoming.locallyDelivered || (existing.bankPending && existing.locallyDelivered))

internal fun filterDeliveryGroups(groups: List<DeliveryGroup>, filter: OrderFilter): List<DeliveryGroup> =
    groups.mapNotNull { group ->
        val visible = group.orders.filter(filter::matches)
        if (visible.isEmpty()) null else group.copy(orders = visible)
    }
