package com.example

import android.app.Application
import com.example.data.local.SmartDebtDatabase
import com.example.data.preferences.AppPreferences
import com.example.data.repository.DebtRepository
import com.example.services.BillingManager
import com.example.services.OverdueReminderWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SmartDebtApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: SmartDebtDatabase
        private set

    lateinit var preferences: AppPreferences
        private set

    lateinit var repository: DebtRepository
        private set

    lateinit var billingManager: BillingManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = SmartDebtDatabase.getInstance(this)
        preferences = AppPreferences(this)
        repository = DebtRepository(database.smartDebtDao())
        billingManager = BillingManager(this) { plan, expiresAt ->
            appScope.launch {
                preferences.setPremium(plan, expiresAt)
            }
        }

        OverdueReminderWorker.createChannel(this)
        OverdueReminderWorker.scheduleDaily9Am(this)
        billingManager.connect()
    }
}
