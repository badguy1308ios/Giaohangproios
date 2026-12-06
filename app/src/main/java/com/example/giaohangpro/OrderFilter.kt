package com.example.giaohangpro

internal fun isOrderDelivered(order: Order): Boolean = order.locallyDelivered || order.bankPending

internal enum class OrderFilter(val label: String) {
    PENDING("Chưa giao"), DELIVERED("Đã giao"), TERMINAL("505 & 515"), BANK("Bank"), ALL("Toàn bộ");

    fun matches(order: Order): Boolean = when (this) {
        PENDING -> !isOrderDelivered(order) && !isOrderAwaitingRedelivery(order)
        DELIVERED -> isOrderDelivered(order)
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
        locallyDelivered = incoming.locallyDelivered || existing.bankPending)

internal fun filterDeliveryGroups(groups: List<DeliveryGroup>, filter: OrderFilter): List<DeliveryGroup> =
    groups.mapNotNull { group ->
        val visible = group.orders.filter(filter::matches)
        if (visible.isEmpty()) null else group.copy(orders = visible)
    }
