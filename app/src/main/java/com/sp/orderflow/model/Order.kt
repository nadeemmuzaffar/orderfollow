package com.sp.orderflow.model

import com.sp.orderflow.adapter.OrderProduct

data class Order(
    val id: String,
    val customerName: String,
    val amount: String,
    val status: String,
    val items: List<OrderProduct> = emptyList(),
    val address: String = "",
    val paymentMethod: String = "COD"
)
