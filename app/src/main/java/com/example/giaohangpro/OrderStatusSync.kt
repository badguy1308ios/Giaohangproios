package com.example.giaohangpro

internal fun orderWithVtmanStatus(order: Order, status: String): Order {
    if (status !in AllowedOrderStatuses) return order
    return order.copy(status = status, redeliveryRedBackground = false, locallyRedelivering = false, locallyDelivered =
        if (order.bankPending) true else if (status in setOf("TT500", "TT506", "TT507", "TT508")) false else order.locallyDelivered)
}
