package com.example.data.repository

import com.example.data.local.CustomerEntity
import com.example.data.local.CustomerType
import com.example.data.local.DebtEntity
import com.example.data.local.DebtItemEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.PaymentMethod
import com.example.data.local.SmartDebtDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.TimeUnit

class DebtRepository(private val dao: SmartDebtDao) {

    val customerCountFlow: Flow<Int> = dao.observeCustomerCount()

    val customerSummariesFlow: Flow<List<CustomerSummary>> = combine(
        dao.observeAllCustomers(),
        dao.observeAllDebts(),
        dao.observeAllDebtItems(),
        dao.observeAllPayments()
    ) { customers, debts, items, payments ->
        val now = System.currentTimeMillis()
        val expiryThreshold = now + TimeUnit.DAYS.toMillis(30)
        val debtsByCustomer = debts.groupBy { it.customerId }
        val itemsByDebt = items.groupBy { it.debtId }
        val paymentsByCustomer = payments.groupBy { it.customerId }

        customers.map { customer ->
            val cDebts = debtsByCustomer[customer.id].orEmpty()
            val cPayments = paymentsByCustomer[customer.id].orEmpty()
            val totalDebt = cDebts.sumOf { it.totalAmount }
            val totalPaid = cPayments.sumOf { it.amount }
            val balance = (totalDebt - totalPaid).coerceAtLeast(0.0)
            val unpaidDebts = cDebts.filter { !it.isPaid }
            val overdueDebts = cDebts.filter { it.isOverdue(now) }
            val overdueAmount = overdueDebts.sumOf { it.remainingAmount }
            val nearestDue = unpaidDebts.mapNotNull { it.dueDate }.minOrNull()
            val expiringCount = cDebts.flatMap { itemsByDebt[it.id].orEmpty() }
                .count { item -> item.expiryDate != null && item.expiryDate <= expiryThreshold }
            val lastActivity = maxOf(
                customer.createdAt,
                cDebts.maxOfOrNull { it.createdAt } ?: 0L,
                cPayments.maxOfOrNull { it.createdAt } ?: 0L
            )

            CustomerSummary(
                customer = customer,
                totalDebt = totalDebt,
                totalPaid = totalPaid,
                balance = balance,
                overdueAmount = overdueAmount,
                unpaidDebtCount = unpaidDebts.size,
                overdueDebtCount = overdueDebts.size,
                nearestDueDate = nearestDue,
                expiringItemsCount = expiringCount,
                lastActivityAt = lastActivity
            )
        }
    }

    val dashboardMetricsFlow: Flow<DashboardMetrics> = combine(
        customerSummariesFlow,
        dao.observeAllDebts(),
        dao.observeAllDebtItems(),
        dao.observeAllPayments()
    ) { summaries, debts, items, payments ->
        val now = System.currentTimeMillis()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val startOfToday = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val startOfMonth = today.withDayOfMonth(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val expiryThreshold = now + TimeUnit.DAYS.toMillis(30)

        val collectedToday = payments.filter { it.createdAt >= startOfToday }.sumOf { it.amount }
        val collectedMonth = payments.filter { it.createdAt >= startOfMonth }.sumOf { it.amount }

        val customerMap = summaries.associateBy { it.customer.id }
        val debtMap = debts.associateBy { it.id }

        val expiringMedicines = items.mapNotNull { item ->
            val exp = item.expiryDate ?: return@mapNotNull null
            if (exp > expiryThreshold) return@mapNotNull null
            val debt = debtMap[item.debtId] ?: return@mapNotNull null
            val cSummary = customerMap[debt.customerId] ?: return@mapNotNull null
            ExpiringMedicineAlert(
                customerId = cSummary.customer.id,
                customerName = cSummary.customer.name,
                itemName = item.name,
                expiryDate = exp,
                isExpired = exp < now
            )
        }.sortedBy { it.expiryDate }.take(10)

        val topDebtors = summaries
            .filter { it.balance > 0.001 }
            .sortedByDescending { it.balance }
            .take(5)

        val recentPayments = payments.take(8).mapNotNull { payment ->
            val name = customerMap[payment.customerId]?.customer?.name ?: return@mapNotNull null
            payment to name
        }

        DashboardMetrics(
            totalCustomers = summaries.size,
            totalOutstanding = summaries.sumOf { it.balance },
            totalDebtAllTime = summaries.sumOf { it.totalDebt },
            collectedToday = collectedToday,
            collectedMonth = collectedMonth,
            overdueTotal = summaries.sumOf { it.overdueAmount },
            overdueCustomersCount = summaries.count { it.isOverdue },
            shopCustomersCount = summaries.count { it.customer.typeEnum == CustomerType.SHOP },
            pharmacyPatientsCount = summaries.count { it.customer.typeEnum == CustomerType.PHARMACY },
            topDebtors = topDebtors,
            expiringMedicines = expiringMedicines,
            recentPayments = recentPayments
        )
    }

    fun observeCustomerDetail(customerId: Long): Flow<CustomerDetailData?> = combine(
        dao.observeCustomerById(customerId),
        dao.observeDebtsForCustomer(customerId),
        dao.observeDebtItemsForCustomer(customerId),
        dao.observePaymentsForCustomer(customerId)
    ) { customer, debts, items, payments ->
        if (customer == null) return@combine null
        val now = System.currentTimeMillis()
        val itemsByDebt = items.groupBy { it.debtId }
        val debtsWithItems = debts.map { debt ->
            DebtWithItems(debt = debt, items = itemsByDebt[debt.id].orEmpty())
        }
        val timeline = (debtsWithItems.map { TimelineEntry.DebtAdded(it) } +
            payments.map { TimelineEntry.PaymentMade(it) })
            .sortedByDescending { it.timestamp }

        val totalDebt = debts.sumOf { it.totalAmount }
        val totalPaid = payments.sumOf { it.amount }
        val balance = (totalDebt - totalPaid).coerceAtLeast(0.0)
        val overdue = debts.filter { it.isOverdue(now) }.sumOf { it.remainingAmount }

        CustomerDetailData(
            customer = customer,
            debtsWithItems = debtsWithItems,
            payments = payments,
            timeline = timeline,
            totalDebt = totalDebt,
            totalPaid = totalPaid,
            balance = balance,
            overdueAmount = overdue
        )
    }

    suspend fun getCustomerCount(): Int = dao.getCustomerCount()

    suspend fun addCustomer(customer: CustomerEntity): Long = dao.insertCustomer(customer)

    suspend fun updateCustomer(customer: CustomerEntity) = dao.updateCustomer(customer)

    suspend fun deleteCustomer(customer: CustomerEntity) = dao.deleteCustomer(customer)

    suspend fun addDebtWithItems(
        customerId: Long,
        items: List<DebtItemEntity>,
        manualTotal: Double?,
        dueDate: Long?,
        notes: String
    ): Long {
        val computedTotal = if (items.isNotEmpty()) {
            items.sumOf { it.lineTotal }
        } else {
            manualTotal ?: 0.0
        }
        val debt = DebtEntity(
            customerId = customerId,
            totalAmount = computedTotal,
            paidAmount = 0.0,
            dueDate = dueDate,
            notes = notes.trim(),
            createdAt = System.currentTimeMillis()
        )
        return dao.createDebtWithItems(debt, items)
    }

    suspend fun deleteDebt(debt: DebtEntity) {
        dao.deleteDebt(debt)
    }

    suspend fun recordPayment(
        customerId: Long,
        amount: Double,
        method: PaymentMethod,
        note: String,
        targetDebtId: Long? = null
    ) {
        if (amount <= 0.0) return
        val payment = PaymentEntity(
            customerId = customerId,
            debtId = targetDebtId,
            amount = amount,
            method = method.name,
            note = note.trim(),
            createdAt = System.currentTimeMillis()
        )
        dao.insertPayment(payment)

        var remainingToApply = amount
        if (targetDebtId != null) {
            val debt = dao.getDebtById(targetDebtId)
            if (debt != null) {
                val applied = minOf(remainingToApply, debt.remainingAmount)
                dao.updateDebt(debt.copy(paidAmount = debt.paidAmount + applied))
                remainingToApply -= applied
            }
        }
        if (remainingToApply > 0.001) {
            val unpaidDebts = dao.getUnpaidDebtsForCustomerOldestFirst(customerId)
            for (debt in unpaidDebts) {
                if (remainingToApply <= 0.001) break
                val canApply = debt.remainingAmount
                val applied = minOf(remainingToApply, canApply)
                dao.updateDebt(debt.copy(paidAmount = debt.paidAmount + applied))
                remainingToApply -= applied
            }
        }
    }

    suspend fun deletePaymentAndReconcile(payment: PaymentEntity) {
        dao.deletePayment(payment)
        // Reconcile paidAmount across all debts for that customer FIFO
        val totalPayments = dao.getAllPaymentsSnapshot()
            .filter { it.customerId == payment.customerId }
            .sumOf { it.amount }
        var remaining = totalPayments
        val debts = dao.getAllDebtsSnapshot()
            .filter { it.customerId == payment.customerId }
            .sortedBy { it.createdAt }
        for (debt in debts) {
            val applied = minOf(remaining, debt.totalAmount).coerceAtLeast(0.0)
            dao.updateDebt(debt.copy(paidAmount = applied))
            remaining -= applied
        }
    }

    suspend fun getFullBackupSnapshot(): BackupSnapshot {
        return BackupSnapshot(
            customers = dao.getAllCustomersSnapshot(),
            debts = dao.getAllDebtsSnapshot(),
            items = dao.getAllDebtItemsSnapshot(),
            payments = dao.getAllPaymentsSnapshot()
        )
    }

    suspend fun restoreBackupSnapshot(snapshot: BackupSnapshot) {
        dao.replaceAllData(
            customers = snapshot.customers,
            debts = snapshot.debts,
            items = snapshot.items,
            payments = snapshot.payments
        )
    }

    data class BackupSnapshot(
        val customers: List<CustomerEntity>,
        val debts: List<DebtEntity>,
        val items: List<DebtItemEntity>,
        val payments: List<PaymentEntity>
    )
}
