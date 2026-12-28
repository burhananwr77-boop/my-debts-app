package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class CustomerType(val labelAr: String) {
    SHOP("عميل محل"),
    PHARMACY("مريض صيدلية")
}

@Entity(
    tableName = "customers",
    indices = [Index(value = ["phone"]), Index(value = ["name"])]
)
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String = "",
    val photoUri: String? = null,
    val address: String = "",
    val customerType: String = CustomerType.SHOP.name,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val typeEnum: CustomerType
        get() = runCatching { CustomerType.valueOf(customerType) }.getOrDefault(CustomerType.SHOP)
}
