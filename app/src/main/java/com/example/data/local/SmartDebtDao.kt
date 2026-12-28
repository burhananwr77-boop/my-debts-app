package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SmartDebtDao {

    @Query("SELECT * FROM customers ORDER BY name COLLATE NOCASE ASC")
    fun observeAllCustomers(): Flow<List<CustomerEntity>>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    fun observeCustomerById(id: Long): Flow<CustomerEntity?>

    @Query("SELECT * FROM customers WHERE id = :id LIMIT 1")
    suspend fun getCustomerById(id: Long): CustomerEntity?

    @Query("SELECT COUNT(*) FROM customers")
    fun observeCustomerCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM customers")
    suspend fun getCustomerCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomer(customer: CustomerEntity): Long

    @Update
    suspend fun updateCustomer(customer: CustomerEntity)

    @Delete
    suspend fun deleteCustomer(customer: CustomerEntity)

    @Query("SELECT * FROM debts ORDER BY createdAt DESC")
    fun observeAllDebts(): Flow<List<DebtEntity>>

    @Query("SELECT * FROM debts WHERE customerId = :customerId ORDER BY createdAt DESC")
    fun observeDebtsForCustomer(customerId: Long): Flow<List<DebtEntity>>

    @Query("SELECT * FROM debts WHERE customerId = :customerId AND totalAmount > paidAmount ORDER BY createdAt ASC")
    suspend fun getUnpaidDebtsForCustomerOldestFirst(customerId: Long): List<DebtEntity>

    @Query("SELECT * FROM debts WHERE id = :debtId LIMIT 1")
    suspend fun getDebtById(debtId: Long): DebtEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebt(debt: DebtEntity): Long

    @Update
    suspend fun updateDebt(debt: DebtEntity)

    @Delete
    suspend fun deleteDebt(debt: DebtEntity)

    @Query("SELECT * FROM debt_items ORDER BY id ASC")
    fun observeAllDebtItems(): Flow<List<DebtItemEntity>>

    @Query("SELECT * FROM debt_items WHERE debtId IN (SELECT id FROM debts WHERE customerId = :customerId) ORDER BY id ASC")
    fun observeDebtItemsForCustomer(customerId: Long): Flow<List<DebtItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebtItems(items: List<DebtItemEntity>)

    @Query("SELECT * FROM debt_items WHERE expiryDate IS NOT NULL AND expiryDate <= :thresholdMillis ORDER BY expiryDate ASC")
    suspend fun getExpiringItems(thresholdMillis: Long): List<DebtItemEntity>

    @Query("SELECT * FROM payments ORDER BY createdAt DESC")
    fun observeAllPayments(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments WHERE customerId = :customerId ORDER BY createdAt DESC")
    fun observePaymentsForCustomer(customerId: Long): Flow<List<PaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayment(payment: PaymentEntity): Long

    @Delete
    suspend fun deletePayment(payment: PaymentEntity)

    // Snapshot queries for backup & WorkManager
    @Query("SELECT * FROM customers ORDER BY id ASC")
    suspend fun getAllCustomersSnapshot(): List<CustomerEntity>

    @Query("SELECT * FROM debts ORDER BY id ASC")
    suspend fun getAllDebtsSnapshot(): List<DebtEntity>

    @Query("SELECT * FROM debt_items ORDER BY id ASC")
    suspend fun getAllDebtItemsSnapshot(): List<DebtItemEntity>

    @Query("SELECT * FROM payments ORDER BY id ASC")
    suspend fun getAllPaymentsSnapshot(): List<PaymentEntity>

    @Query("DELETE FROM debt_items")
    suspend fun clearDebtItems()

    @Query("DELETE FROM payments")
    suspend fun clearPayments()

    @Query("DELETE FROM debts")
    suspend fun clearDebts()

    @Query("DELETE FROM customers")
    suspend fun clearCustomers()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomers(customers: List<CustomerEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDebts(debts: List<DebtEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayments(payments: List<PaymentEntity>)

    @Transaction
    suspend fun createDebtWithItems(debt: DebtEntity, items: List<DebtItemEntity>): Long {
        val debtId = insertDebt(debt)
        if (items.isNotEmpty()) {
            insertDebtItems(items.map { it.copy(debtId = debtId) })
        }
        return debtId
    }

    @Transaction
    suspend fun replaceAllData(
        customers: List<CustomerEntity>,
        debts: List<DebtEntity>,
        items: List<DebtItemEntity>,
        payments: List<PaymentEntity>
    ) {
        clearDebtItems()
        clearPayments()
        clearDebts()
        clearCustomers()
        if (customers.isNotEmpty()) insertCustomers(customers)
        if (debts.isNotEmpty()) insertDebts(debts)
        if (items.isNotEmpty()) insertDebtItems(items)
        if (payments.isNotEmpty()) insertPayments(payments)
    }
}
