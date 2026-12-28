package com.example.data.repository

import com.example.data.local.CustomerEntity
import com.example.data.local.DebtEntity
import com.example.data.local.DebtItemEntity
import com.example.data.local.PaymentEntity

data class CustomerSummary(
    val customer: CustomerEntity,
    val totalDebt: Double,
    val totalPaid: Double,
    val balance: Double,
    val overdueAmount: Double,
    val unpaidDebtCount: Int,
    val overdueDebtCount: Int,
    val nearestDueDate: Long?,
    val expiringItemsCount: Int,
    val lastActivityAt: Long
) {
    val isOverdue: Boolean get() = overdueAmount > 0.001
    val isPaid: Boolean get() = totalDebt > 0.0 && balance <= 0.001
    val hasUnpaidDebt: Boolean get() = balance > 0.001
}

data class ExpiringMedicineAlert(
    val customerId: Long,
    val customerName: String,
    val itemName: String,
    val expiryDate: Long,
    val isExpired: Boolean
)

data class DashboardMetrics(
    val totalCustomers: Int = 0,
    val totalOutstanding: Double = 0.0,
    val totalDebtAllTime: Double = 0.0,
    val collectedToday: Double = 0.0,
    val collectedMonth: Double = 0.0,
    val overdueTotal: Double = 0.0,
    val overdueCustomersCount: Int = 0,
    val shopCustomersCount: Int = 0,
    val pharmacyPatientsCount: Int = 0,
    val topDebtors: List<CustomerSummary> = emptyList(),
    val expiringMedicines: List<ExpiringMedicineAlert> = emptyList(),
    val recentPayments: List<Pair<PaymentEntity, String>> = emptyList()
)

data class DebtWithItems(
    val debt: DebtEntity,
    val items: List<DebtItemEntity>
)

sealed interface TimelineEntry {
    val timestamp: Long

    data class DebtAdded(
        val debtWithItems: DebtWithItems,
        override val timestamp: Long = debtWithItems.debt.createdAt
    ) : TimelineEntry

    data class PaymentMade(
        val payment: PaymentEntity,
        override val timestamp: Long = payment.createdAt
    ) : TimelineEntry
}

data class CustomerDetailData(
    val customer: CustomerEntity,
    val debtsWithItems: List<DebtWithItems>,
    val payments: List<PaymentEntity>,
    val timeline: List<TimelineEntry>,
    val totalDebt: Double,
    val totalPaid: Double,
    val balance: Double,
    val overdueAmount: Double
)

data class DraftDebtItem(
    val id: Long = System.nanoTime(),
    val name: String = "",
    val quantity: String = "1",
    val unitPrice: String = "",
    val expiryDate: Long? = null
)
