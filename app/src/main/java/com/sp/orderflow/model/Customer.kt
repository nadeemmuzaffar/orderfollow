package com.sp.orderflow.model

data class Customer(
    val name: String,
    val phone: String,
    val address: String,
    val totalOrders: Int
)
