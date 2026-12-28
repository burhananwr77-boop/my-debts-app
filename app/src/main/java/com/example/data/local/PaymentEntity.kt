package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class PaymentMethod(val labelAr: String) {
    CASH("نقداً"),
    TRANSFER("حوالة"),
    OTHER("أخرى")
}

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = DebtEntity::class,
            parentColumns = ["id"],
            childColumns = ["debtId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["customerId"]), Index(value = ["debtId"]), Index(value = ["createdAt"])]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val debtId: Long? = null,
    val amount: Double,
    val method: String = PaymentMethod.CASH.name,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val methodEnum: PaymentMethod
        get() = runCatching { PaymentMethod.valueOf(method) }.getOrDefault(PaymentMethod.CASH)
}
