package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.CustomerEntity
import com.example.data.local.CustomerType
import com.example.data.local.DebtEntity
import com.example.data.local.DebtItemEntity
import com.example.data.local.PaymentEntity
import com.example.data.local.PaymentMethod
import com.example.data.preferences.UserSettings
import com.example.data.repository.CustomerDetailData
import com.example.data.repository.TimelineEntry
import com.example.services.Formatters
import com.example.services.WhatsAppHelper
import com.example.ui.components.CustomerAvatar
import com.example.ui.components.CustomerTypeBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.StatusOverdueContainer
import com.example.ui.theme.StatusPaid
import com.example.ui.theme.StatusPaidContainer
import com.example.ui.theme.TealDark
import com.example.ui.theme.TealDeepest
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.WhatsAppGreen
import java.util.concurrent.TimeUnit

@Composable
fun CustomerDetailScreen(
    detail: CustomerDetailData?,
    settings: UserSettings,
    onBack: () -> Unit,
    onEditCustomer: (CustomerEntity) -> Unit,
    onDeleteCustomer: (CustomerEntity) -> Unit,
    onAddDebt: (items: List<DebtItemEntity>, manualTotal: Double?, dueDate: Long?, notes: String) -> Unit,
    onDeleteDebt: (DebtEntity) -> Unit,
    onRecordPayment: (amount: Double, method: PaymentMethod, note: String) -> Unit,
    onDeletePayment: (PaymentEntity) -> Unit,
    onSendWhatsApp: (CustomerDetailData) -> Unit,
    onShareStatement: (CustomerDetailData) -> Unit,
    onExportPdf: (CustomerDetailData) -> Unit,
    onOpenPaywall: () -> Unit
) {
    val context = LocalContext.current
    var showAddDebt by remember { mutableStateOf(false) }
    var showAddPayment by remember { mutableStateOf(false) }
    var showDeleteCustomerConfirm by remember { mutableStateOf(false) }
    var debtToDelete by remember { mutableStateOf<DebtEntity?>(null) }
    var paymentToDelete by remember { mutableStateOf<PaymentEntity?>(null) }

    if (detail == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("جاري تحميل بيانات العميل...")
        }
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding()),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // Header Profile
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(colors = listOf(TealDeepest, TealDark, TealPrimary)),
                            shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
                        )
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("detail_back_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "رجوع",
                                    tint = Color.White
                                )
                            }
                            Text(
                                text = "تفاصيل الحساب",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { WhatsAppHelper.dialCustomer(context, detail.customer.phone) },
                                modifier = Modifier.testTag("detail_call_btn")
                            ) {
                                Icon(Icons.Default.Call, contentDescription = "اتصال", tint = Color.White)
                            }
                            IconButton(
                                onClick = { onEditCustomer(detail.customer) },
                                modifier = Modifier.testTag("detail_edit_btn")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = Color.White)
                            }
                            IconButton(
                                onClick = { showDeleteCustomerConfirm = true },
                                modifier = Modifier.testTag("detail_delete_btn")
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "حذف", tint = Color(0xFFFCA5A5))
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CustomerAvatar(
                                name = detail.customer.name,
                                photoUri = detail.customer.photoUri,
                                customerType = detail.customer.typeEnum,
                                size = 62.dp
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = detail.customer.name,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                CustomerTypeBadge(type = detail.customer.typeEnum)
                                if (detail.customer.phone.isNotBlank() || detail.customer.address.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = listOfNotNull(
                                            detail.customer.phone.takeIf { it.isNotBlank() },
                                            detail.customer.address.takeIf { it.isNotBlank() }
                                        ).joinToString(" • "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFCCFBF1)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))

                        // Summary Row
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp, horizontal = 8.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                DetailBalanceStat(
                                    label = "المتبقي",
                                    value = Formatters.money(detail.balance, settings.currency),
                                    valueColor = if (detail.overdueAmount > 0.0) Color(0xFFFECACA) else GoldAccent
                                )
                                DetailBalanceStat(
                                    label = "المسدد",
                                    value = Formatters.money(detail.totalPaid, settings.currency),
                                    valueColor = Color(0xFFA7F3D0)
                                )
                                DetailBalanceStat(
                                    label = "الإجمالي",
                                    value = Formatters.money(detail.totalDebt, settings.currency),
                                    valueColor = Color.White
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }

            // 4 Quick Actions
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DetailActionTile(
                        label = "دين جديد",
                        icon = Icons.Default.AddShoppingCart,
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.error,
                        testTag = "detail_add_debt_btn",
                        onClick = { showAddDebt = true },
                        modifier = Modifier.weight(1f)
                    )
                    DetailActionTile(
                        label = "سداد دفعة",
                        icon = Icons.Default.Payments,
                        containerColor = StatusPaidContainer,
                        contentColor = StatusPaid,
                        testTag = "detail_add_payment_btn",
                        onClick = { showAddPayment = true },
                        modifier = Modifier.weight(1f)
                    )
                    DetailActionTile(
                        label = "واتساب",
                        icon = Icons.Default.Chat,
                        containerColor = WhatsAppGreen.copy(alpha = 0.14f),
                        contentColor = WhatsAppGreen,
                        testTag = "detail_whatsapp_btn",
                        onClick = {
                            if (settings.isPremiumActive || detail.balance > 0) {
                                onSendWhatsApp(detail)
                            } else {
                                onSendWhatsApp(detail)
                            }
                        },
                        modifier = Modifier.weight(1f)
                    )
                    DetailActionTile(
                        label = "PDF",
                        icon = Icons.Default.PictureAsPdf,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        testTag = "detail_pdf_btn",
                        onClick = { onExportPdf(detail) },
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedButton(
                    onClick = { onShareStatement(detail) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 10.dp)
                        .height(48.dp)
                        .testTag("detail_share_statement_btn")
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "مشاركة كشف الحساب (ملخص نصي)",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Customer notes
            if (detail.customer.notes.isNotBlank()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = "ملاحظة: ${detail.customer.notes}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // Timeline Header
            item {
                Text(
                    text = "سجل الحركات والدفعات (${detail.timeline.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            if (detail.timeline.isEmpty()) {
                item {
                    EmptyStateView(
                        imageRes = R.drawable.img_empty_debts,
                        title = "لا توجد حركات مسجلة بعد",
                        subtitle = "سجّل أول دين بالأصناف أو الدواء، أو أضف دفعة مالية لهذا العميل.",
                        actionLabel = "تسجيل دين جديد",
                        onAction = { showAddDebt = true }
                    )
                }
            } else {
                items(
                    items = detail.timeline,
                    key = { entry ->
                        when (entry) {
                            is TimelineEntry.DebtAdded -> "d_${entry.debtWithItems.debt.id}"
                            is TimelineEntry.PaymentMade -> "p_${entry.payment.id}"
                        }
                    }
                ) { entry ->
                    when (entry) {
                        is TimelineEntry.DebtAdded -> {
                            DebtTimelineCard(
                                debt = entry.debtWithItems.debt,
                                items = entry.debtWithItems.items,
                                currency = settings.currency,
                                isPharmacy = detail.customer.typeEnum == CustomerType.PHARMACY,
                                onDelete = { debtToDelete = entry.debtWithItems.debt },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                            )
                        }
                        is TimelineEntry.PaymentMade -> {
                            PaymentTimelineCard(
                                payment = entry.payment,
                                currency = settings.currency,
                                onDelete = { paymentToDelete = entry.payment },
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDebt) {
        AddDebtSheet(
            isPharmacy = detail.customer.typeEnum == CustomerType.PHARMACY,
            currency = settings.currency,
            defaultOverdueDays = settings.defaultOverdueDays,
            onDismiss = { showAddDebt = false },
            onSave = { items, manualTotal, dueDate, notes ->
                onAddDebt(items, manualTotal, dueDate, notes)
                showAddDebt = false
            }
        )
    }

    if (showAddPayment) {
        AddPaymentSheet(
            remainingBalance = detail.balance,
            currency = settings.currency,
            onDismiss = { showAddPayment = false },
            onSave = { amount, method, note ->
                onRecordPayment(amount, method, note)
                showAddPayment = false
            }
        )
    }

    if (showDeleteCustomerConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteCustomerConfirm = false },
            title = { Text("حذف العميل") },
            text = { Text("هل أنت متأكد من حذف «${detail.customer.name}» وجميع ديونه ودفعاته؟ لا يمكن التراجع عن هذا الإجراء.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteCustomerConfirm = false
                        onDeleteCustomer(detail.customer)
                    }
                ) {
                    Text("حذف نهائي", color = StatusOverdue)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteCustomerConfirm = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    debtToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { debtToDelete = null },
            title = { Text("حذف سجل الدين") },
            text = { Text("سيتم حذف هذا الدين بمبلغ ${Formatters.money(target.totalAmount, settings.currency)}.") },
            confirmButton = {
                TextButton(onClick = { onDeleteDebt(target); debtToDelete = null }) {
                    Text("حذف", color = StatusOverdue)
                }
            },
            dismissButton = {
                TextButton(onClick = { debtToDelete = null }) { Text("إلغاء") }
            }
        )
    }

    paymentToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { paymentToDelete = null },
            title = { Text("حذف الدفعة") },
            text = { Text("سيتم حذف الدفعة بمبلغ ${Formatters.money(target.amount, settings.currency)} وإعادة احتساب رصيد العميل.") },
            confirmButton = {
                TextButton(onClick = { onDeletePayment(target); paymentToDelete = null }) {
                    Text("حذف", color = StatusOverdue)
                }
            },
            dismissButton = {
                TextButton(onClick = { paymentToDelete = null }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
private fun DetailBalanceStat(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFCCFBF1)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun DetailActionTile(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(68.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(16.dp),
        color = containerColor
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DebtTimelineCard(
    debt: DebtEntity,
    items: List<DebtItemEntity>,
    currency: String,
    isPharmacy: Boolean,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val overdue = debt.isOverdue()
    val statusBg = when {
        debt.isPaid -> StatusPaidContainer
        overdue -> StatusOverdueContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val statusColor = when {
        debt.isPaid -> StatusPaid
        overdue -> StatusOverdue
        else -> MaterialTheme.colorScheme.onSecondaryContainer
    }
    val statusText = when {
        debt.isPaid -> "مدفوع بالكامل"
        overdue -> "متأخر"
        else -> "متبقي ${Formatters.money(debt.remainingAmount, currency)}"
    }
    val expiryThreshold = System.currentTimeMillis() + TimeUnit.DAYS.toMillis(30)

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.errorContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isPharmacy) Icons.Default.MedicalServices else Icons.Default.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = Formatters.money(debt.totalAmount, currency),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = Formatters.dateTime(debt.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusBg
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "حذف الدين",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (debt.dueDate != null) {
                Text(
                    text = "تاريخ الاستحقاق: ${Formatters.date(debt.dueDate)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (overdue) StatusOverdue else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (items.isNotEmpty()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    items.forEach { item ->
                        val isSoonExpiring = item.expiryDate != null && item.expiryDate <= expiryThreshold
                        val isExpired = item.expiryDate != null && item.expiryDate < System.currentTimeMillis()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "• ${item.name}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${Formatters.quantity(item.quantity)} × ${Formatters.money(item.unitPrice, currency)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (item.expiryDate != null) {
                                    Text(
                                        text = if (isExpired) "⚠ منتهي الصلاحية: ${Formatters.date(item.expiryDate)}"
                                        else "صلاحية الدواء: ${Formatters.date(item.expiryDate)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isExpired) StatusOverdue else if (isSoonExpiring) GoldAccent else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Text(
                                text = Formatters.money(item.lineTotal, currency),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            if (debt.notes.isNotBlank()) {
                Text(
                    text = "ملاحظة: ${debt.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun PaymentTimelineCard(
    payment: PaymentEntity,
    currency: String,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(StatusPaidContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Payments,
                    contentDescription = null,
                    tint = StatusPaid,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "+${Formatters.money(payment.amount, currency)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = StatusPaid
                )
                Text(
                    text = "${payment.methodEnum.labelAr} • ${Formatters.dateTime(payment.createdAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (payment.note.isNotBlank()) {
                    Text(
                        text = payment.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "حذف الدفعة",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
