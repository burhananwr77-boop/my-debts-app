package com.example.ui

import android.app.Activity
import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.SmartDebtApp
import com.example.data.local.CustomerEntity
import com.example.data.local.CustomerType
import com.example.data.local.DebtItemEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.PaymentMethod
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.PremiumPlan
import com.example.data.preferences.ThemeMode
import com.example.data.preferences.UserSettings
import com.example.data.repository.CustomerDetailData
import com.example.data.repository.CustomerSummary
import com.example.data.repository.DashboardMetrics
import com.example.services.ActivationCodeValidator
import com.example.services.BackupManager
import com.example.services.BillingUiState
import com.example.services.OverdueReminderWorker
import com.example.services.PdfExporter
import com.example.services.WhatsAppHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class CustomerFilter(val labelAr: String) {
    ALL("الكل"),
    UNPAID("غير مسدد"),
    OVERDUE("متأخر"),
    PAID("مسدد"),
    SHOP("محلات"),
    PHARMACY("صيدليات")
}

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as SmartDebtApp
    private val repository = app.repository
    private val preferences = app.preferences
    private val billingManager = app.billingManager

    val settings: StateFlow<UserSettings> = preferences.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val dashboardMetrics: StateFlow<DashboardMetrics> = repository.dashboardMetricsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardMetrics())

    val allCustomerSummaries: StateFlow<List<CustomerSummary>> = repository.customerSummariesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val customerCount: StateFlow<Int> = repository.customerCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val billingState: StateFlow<BillingUiState> = billingManager.state

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedFilter = MutableStateFlow(CustomerFilter.ALL)
    val selectedFilter: StateFlow<CustomerFilter> = _selectedFilter.asStateFlow()

    val filteredCustomers: StateFlow<List<CustomerSummary>> = combine(
        allCustomerSummaries,
        _searchQuery,
        _selectedFilter
    ) { list, query, filter ->
        val q = query.trim().lowercase()
        list.filter { summary ->
            val matchesQuery = q.isEmpty() ||
                summary.customer.name.lowercase().contains(q) ||
                summary.customer.phone.lowercase().contains(q) ||
                summary.customer.address.lowercase().contains(q)

            val matchesFilter = when (filter) {
                CustomerFilter.ALL -> true
                CustomerFilter.UNPAID -> summary.hasUnpaidDebt
                CustomerFilter.OVERDUE -> summary.isOverdue
                CustomerFilter.PAID -> summary.isPaid
                CustomerFilter.SHOP -> summary.customer.typeEnum == CustomerType.SHOP
                CustomerFilter.PHARMACY -> summary.customer.typeEnum == CustomerType.PHARMACY
            }
            matchesQuery && matchesFilter
        }.sortedWith(
            compareByDescending<CustomerSummary> { it.isOverdue }
                .thenByDescending { it.balance }
                .thenBy { it.customer.name }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilter(filter: CustomerFilter) {
        _selectedFilter.value = filter
    }

    fun observeCustomerDetail(customerId: Long): StateFlow<CustomerDetailData?> {
        return repository.observeCustomerDetail(customerId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    }

    fun canAddCustomer(): Boolean {
        val currentSettings = settings.value
        if (currentSettings.isPremiumActive) return true
        return customerCount.value < AppPreferences.FREE_CUSTOMER_LIMIT
    }

    fun saveCustomer(
        existing: CustomerEntity?,
        name: String,
        phone: String,
        photoUri: String?,
        address: String,
        type: CustomerType,
        notes: String,
        onSaved: (Long) -> Unit = {},
        onLimitReached: () -> Unit = {}
    ) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            emitToast("يرجى إدخال اسم العميل")
            return
        }
        viewModelScope.launch {
            if (existing == null) {
                val count = repository.getCustomerCount()
                if (!settings.value.isPremiumActive && count >= AppPreferences.FREE_CUSTOMER_LIMIT) {
                    onLimitReached()
                    return@launch
                }
                val id = repository.addCustomer(
                    CustomerEntity(
                        name = cleanName,
                        phone = phone.trim(),
                        photoUri = photoUri,
                        address = address.trim(),
                        customerType = type.name,
                        notes = notes.trim()
                    )
                )
                emitToast("تم إضافة العميل «$cleanName» بنجاح")
                onSaved(id)
            } else {
                repository.updateCustomer(
                    existing.copy(
                        name = cleanName,
                        phone = phone.trim(),
                        photoUri = photoUri,
                        address = address.trim(),
                        customerType = type.name,
                        notes = notes.trim()
                    )
                )
                emitToast("تم تحديث بيانات العميل")
                onSaved(existing.id)
            }
        }
    }

    fun deleteCustomer(customer: CustomerEntity, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteCustomer(customer)
            emitToast("تم حذف العميل «${customer.name}»")
            onDeleted()
        }
    }

    fun addDebt(
        customerId: Long,
        items: List<DebtItemEntity>,
        manualTotal: Double?,
        dueDate: Long?,
        notes: String,
        onSuccess: () -> Unit = {}
    ) {
        val computed = if (items.isNotEmpty()) items.sumOf { it.lineTotal } else (manualTotal ?: 0.0)
        if (computed <= 0.0) {
            emitToast("يرجى إدخال مبلغ صحيح أو إضافة صنف بسعر أكبر من صفر")
            return
        }
        viewModelScope.launch {
            repository.addDebtWithItems(customerId, items, manualTotal, dueDate, notes)
            emitToast("تم تسجيل الدين بنجاح")
            onSuccess()
        }
    }

    fun deleteDebt(debt: com.example.data.local.DebtEntity) {
        viewModelScope.launch {
            repository.deleteDebt(debt)
            emitToast("تم حذف السجل")
        }
    }

    fun recordPayment(
        customerId: Long,
        amount: Double,
        method: PaymentMethod,
        note: String,
        onSuccess: () -> Unit = {}
    ) {
        if (amount <= 0.0) {
            emitToast("يرجى إدخال مبلغ دفعة صحيح")
            return
        }
        viewModelScope.launch {
            repository.recordPayment(customerId, amount, method, note)
            emitToast("تم تسجيل الدفعة بنجاح")
            onSuccess()
        }
    }

    fun deletePayment(payment: PaymentEntity) {
        viewModelScope.launch {
            repository.deletePaymentAndReconcile(payment)
            emitToast("تم حذف الدفعة وإعادة احتساب الرصيد")
        }
    }

    fun sendWhatsAppReminder(summary: CustomerSummary) {
        val s = settings.value
        val message = WhatsAppHelper.buildReminderMessage(
            shopName = s.shopName,
            customerName = summary.customer.name,
            remainingBalance = summary.balance,
            currency = s.currency,
            nearestDueDate = summary.nearestDueDate,
            isOverdue = summary.isOverdue
        )
        WhatsAppHelper.sendReminder(app, summary.customer.phone, s.countryDialCode, message)
    }

    fun sendWhatsAppReminderForDetail(detail: CustomerDetailData) {
        val s = settings.value
        val now = System.currentTimeMillis()
        val nearestDue = detail.debtsWithItems.map { it.debt }
            .filter { !it.isPaid }
            .mapNotNull { it.dueDate }
            .minOrNull()
        val message = WhatsAppHelper.buildReminderMessage(
            shopName = s.shopName,
            customerName = detail.customer.name,
            remainingBalance = detail.balance,
            currency = s.currency,
            nearestDueDate = nearestDue,
            isOverdue = detail.overdueAmount > 0.001 || (nearestDue != null && nearestDue < now)
        )
        WhatsAppHelper.sendReminder(app, detail.customer.phone, s.countryDialCode, message)
    }

    fun shareCustomerStatement(detail: CustomerDetailData) {
        val s = settings.value
        val summaryText = WhatsAppHelper.buildCustomerStatementText(
            shopName = s.shopName,
            shopPhone = s.shopPhone,
            currency = s.currency,
            detail = detail
        )
        WhatsAppHelper.shareTextStatement(
            context = app,
            text = summaryText,
            subject = "كشف حساب - ${detail.customer.name}"
        )
    }

    fun exportPdf(detail: CustomerDetailData) {
        val s = settings.value
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                PdfExporter.exportAndShareStatement(
                    context = app,
                    shopName = s.shopName,
                    shopPhone = s.shopPhone,
                    currency = s.currency,
                    detail = detail
                )
            }
            if (result.isFailure) {
                emitToast("حدث خطأ أثناء إنشاء ملف PDF")
            }
        }
    }

    // Backup & Restore
    suspend fun buildJsonBackup(): String = withContext(Dispatchers.IO) {
        val snapshot = repository.getFullBackupSnapshot()
        BackupManager.serializeToJson(snapshot)
    }

    suspend fun buildExcelBackup(): String = withContext(Dispatchers.IO) {
        val snapshot = repository.getFullBackupSnapshot()
        BackupManager.generateExcelXml(snapshot, settings.value.currency)
    }

    fun shareJsonBackup() {
        viewModelScope.launch {
            val json = buildJsonBackup()
            withContext(Dispatchers.IO) {
                BackupManager.shareFile(
                    context = app,
                    fileName = "smartdebt_backup_${System.currentTimeMillis()}.json",
                    content = json,
                    mimeType = "application/json",
                    title = "حفظ النسخة الاحتياطية (Google Drive / مشاركة)"
                )
            }
            preferences.setLastBackupAt(System.currentTimeMillis())
        }
    }

    fun shareExcelExport() {
        viewModelScope.launch {
            val xls = buildExcelBackup()
            withContext(Dispatchers.IO) {
                BackupManager.shareFile(
                    context = app,
                    fileName = "smartdebt_report_${System.currentTimeMillis()}.xls",
                    content = xls,
                    mimeType = "application/vnd.ms-excel",
                    title = "تصدير ملف Excel للعملاء والديون"
                )
            }
            preferences.setLastBackupAt(System.currentTimeMillis())
        }
    }

    fun saveTextToUri(uri: Uri, content: String, successMsg: String) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    app.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(content.toByteArray(Charsets.UTF_8))
                    } ?: error("Cannot open output stream")
                }
            }
            if (result.isSuccess) {
                preferences.setLastBackupAt(System.currentTimeMillis())
                emitToast(successMsg)
            } else {
                emitToast("تعذر حفظ الملف. يرجى اختيار موقع آخر.")
            }
        }
    }

    fun restoreJsonFromUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val text = app.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readText()
                    } ?: error("تعذر قراءة الملف")
                    val parsed = BackupManager.parseFromJson(text).getOrThrow()
                    repository.restoreBackupSnapshot(parsed)
                    parsed.customers.size
                }
            }
            result.onSuccess { count ->
                emitToast("تمت الاستعادة بنجاح ($count عميل)")
            }.onFailure {
                emitToast("ملف النسخة الاحتياطية غير صالح أو تالف")
            }
        }
    }

    // Settings & Security
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setShopInfo(name: String, phone: String, currency: String, dialCode: String) {
        viewModelScope.launch {
            preferences.setShopInfo(name, phone, currency, dialCode)
            emitToast("تم حفظ إعدادات المتجر")
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setNotificationsEnabled(enabled)
            if (enabled) OverdueReminderWorker.scheduleDaily9Am(app)
            else OverdueReminderWorker.cancel(app)
            emitToast(if (enabled) "تم تفعيل التذكير اليومي الساعة 9 صباحاً" else "تم إيقاف التذكيرات")
        }
    }

    fun setDefaultOverdueDays(days: Int) {
        viewModelScope.launch { preferences.setDefaultOverdueDays(days) }
    }

    fun setPin(pin: String) {
        viewModelScope.launch {
            preferences.setPin(pin)
            _isUnlocked.value = true
            emitToast("تم تفعيل رمز القفل PIN بنجاح")
        }
    }

    fun clearPin() {
        viewModelScope.launch {
            preferences.clearPin()
            _isUnlocked.value = true
            emitToast("تم تعطيل قفل التطبيق")
        }
    }

    fun verifyPin(pin: String): Boolean {
        val ok = preferences.verifyPin(pin, settings.value)
        if (ok) _isUnlocked.value = true
        return ok
    }

    fun unlockWithBiometric() {
        _isUnlocked.value = true
    }

    fun setBiometricEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setBiometricEnabled(enabled)
            emitToast(if (enabled) "تم تفعيل الدخول بالبصمة" else "تم إيقاف الدخول بالبصمة")
        }
    }

    // Billing & Yemen Activation Code
    fun launchPurchase(activity: Activity, productId: String) {
        billingManager.launchPurchase(activity, productId)
    }

    fun restorePurchases() {
        billingManager.restorePurchases()
        emitToast("جاري التحقق من المشتريات السابقة...")
    }

    fun redeemActivationCode(code: String, onSuccess: () -> Unit = {}) {
        when (val res = ActivationCodeValidator.validate(code)) {
            is ActivationCodeValidator.ValidationResult.Valid -> {
                viewModelScope.launch {
                    preferences.setPremium(res.plan, res.expiresAt)
                    val msg = if (res.plan == PremiumPlan.LIFETIME) {
                        "تم تفعيل النسخة الكاملة مدى الحياة بنجاح!"
                    } else {
                        "تم تفعيل الباقة الاحترافية لمدة سنة كاملة بنجاح!"
                    }
                    emitToast(msg)
                    onSuccess()
                }
            }
            is ActivationCodeValidator.ValidationResult.Invalid -> {
                emitToast(res.messageAr)
            }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            preferences.setOnboardingCompleted()
        }
    }

    private fun emitToast(message: String) {
        _toastEvents.tryEmit(message)
    }
}
