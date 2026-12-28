package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.UserSettings
import com.example.data.repository.CustomerSummary
import com.example.services.Formatters
import com.example.services.WhatsAppHelper
import com.example.ui.CustomerFilter
import com.example.ui.components.CustomerAvatar
import com.example.ui.components.CustomerTypeBadge
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PremiumStatusChip
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.StatusOverdueContainer
import com.example.ui.theme.StatusPaid
import com.example.ui.theme.StatusPaidContainer
import com.example.ui.theme.TealDark
import com.example.ui.theme.WhatsAppGreen

@Composable
fun CustomersScreen(
    customers: List<CustomerSummary>,
    totalCustomerCount: Int,
    searchQuery: String,
    selectedFilter: CustomerFilter,
    settings: UserSettings,
    onSearchChange: (String) -> Unit,
    onFilterChange: (CustomerFilter) -> Unit,
    onAddCustomerClick: () -> Unit,
    onCustomerClick: (Long) -> Unit,
    onWhatsAppClick: (CustomerSummary) -> Unit,
    onOpenPaywall: () -> Unit
) {
    val context = LocalContext.current

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddCustomerClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = Color.White,
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .testTag("add_customer_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.PersonAdd,
                    contentDescription = "إضافة عميل جديد"
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            // Header
            Surface(
                color = TealDark,
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "العملاء (${customers.size})",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        PremiumStatusChip(
                            isPremium = settings.isPremiumActive,
                            customerCount = totalCustomerCount,
                            freeLimit = AppPreferences.FREE_CUSTOMER_LIMIT,
                            onClick = onOpenPaywall
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("customers_search_input"),
                        placeholder = { Text("ابحث بالاسم أو رقم الهاتف أو العنوان...") },
                        leadingIcon = {
                            Icon(Icons.Default.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "مسح البحث")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = GoldAccent,
                            unfocusedBorderColor = Color.Transparent
                        )
                    )
                }
            }

            // Filter Chips
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(CustomerFilter.entries) { filter ->
                    val selected = filter == selectedFilter
                    FilterChip(
                        selected = selected,
                        onClick = { onFilterChange(filter) },
                        label = { Text(filter.labelAr) },
                        modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            if (customers.isEmpty()) {
                EmptyStateView(
                    imageRes = if (totalCustomerCount == 0) R.drawable.img_empty_customers else R.drawable.img_empty_debts,
                    title = if (totalCustomerCount == 0) "قائمة العملاء فارغة" else "لا توجد نتائج مطابقة",
                    subtitle = if (totalCustomerCount == 0) {
                        "أضف عملائك من المتجر أو الصيدلية وابدأ بتسجيل الديون والأصناف بكل دقة."
                    } else {
                        "جرّب تغيير كلمة البحث أو اختيار تصنيف آخر."
                    },
                    actionLabel = if (totalCustomerCount == 0) "إضافة عميل جديد" else null,
                    onAction = if (totalCustomerCount == 0) onAddCustomerClick else null
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(customers, key = { it.customer.id }) { summary ->
                        CustomerListCard(
                            summary = summary,
                            currency = settings.currency,
                            onClick = { onCustomerClick(summary.customer.id) },
                            onWhatsAppClick = { onWhatsAppClick(summary) },
                            onCallClick = { WhatsAppHelper.dialCustomer(context, summary.customer.phone) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerListCard(
    summary: CustomerSummary,
    currency: String,
    onClick: () -> Unit,
    onWhatsAppClick: () -> Unit,
    onCallClick: () -> Unit
) {
    val statusBg = when {
        summary.isOverdue -> StatusOverdueContainer
        summary.isPaid -> StatusPaidContainer
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val statusColor = when {
        summary.isOverdue -> StatusOverdue
        summary.isPaid -> StatusPaid
        else -> MaterialTheme.colorScheme.primary
    }
    val statusLabel = when {
        summary.isOverdue -> "متأخر"
        summary.isPaid -> "مسدد"
        summary.hasUnpaidDebt -> "غير مسدد"
        else -> "لا توجد ديون"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("customer_card_${summary.customer.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CustomerAvatar(
                    name = summary.customer.name,
                    photoUri = summary.customer.photoUri,
                    customerType = summary.customer.typeEnum,
                    size = 50.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = summary.customer.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CustomerTypeBadge(type = summary.customer.typeEnum)
                        if (summary.expiringItemsCount > 0) {
                            Icon(
                                imageVector = Icons.Default.MedicalServices,
                                contentDescription = "دواء قريب الانتهاء",
                                tint = GoldAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (summary.customer.phone.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = summary.customer.phone,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = Formatters.money(summary.balance, currency),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (summary.isOverdue) StatusOverdue else MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = statusBg
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (summary.hasUnpaidDebt || summary.customer.phone.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = summary.nearestDueDate?.let { "الاستحقاق: ${Formatters.date(it)}" }
                            ?: "آخر حركة: ${Formatters.date(summary.lastActivityAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (summary.isOverdue) StatusOverdue else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row {
                        if (summary.customer.phone.isNotBlank()) {
                            IconButton(
                                onClick = onCallClick,
                                modifier = Modifier.testTag("customer_call_${summary.customer.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Call,
                                    contentDescription = "اتصال بالعميل",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        if (summary.hasUnpaidDebt) {
                            IconButton(
                                onClick = onWhatsAppClick,
                                modifier = Modifier.testTag("customer_whatsapp_${summary.customer.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Chat,
                                    contentDescription = "إرسال تذكير واتساب",
                                    tint = WhatsAppGreen,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
