package com.miapp.xanokotlin.model

import com.google.gson.annotations.SerializedName

data class Order(
    val id: Int,
    @SerializedName("created_at")
    val createdAt: Long,
    @SerializedName("user_id")
    val userId: Int,
    val status: String,
    val items: List<OrderItem>?,

    // Fields expected by the adapter
    @SerializedName("user_name") // Assuming the API provides this field
    val userName: String?,
    val total: Double? // Assuming the API provides this field
)

data class OrderItem(
    val id: Int,
    @SerializedName("order_id")
    val orderId: Int,
    @SerializedName("shirt_id")
    val shirtId: Int,
    val quantity: Int,
    val price: Double // Assuming price per item is stored
)
