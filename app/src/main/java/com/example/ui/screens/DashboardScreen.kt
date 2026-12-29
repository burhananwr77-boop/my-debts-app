package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.UserSettings
import com.example.data.repository.CustomerSummary
import com.example.data.repository.DashboardMetrics
import com.example.data.repository.ExpiringMedicineAlert
import com.example.services.Formatters
import com.example.ui.components.CustomerAvatar
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PremiumStatusChip
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.StatusOverdue
import com.example.ui.theme.StatusPaid
import com.example.ui.theme.TealDark
import com.example.ui.theme.TealDeepest
import com.example.ui.theme.TealPrimary

@Composable
fun DashboardScreen(
    metrics: DashboardMetrics,
    settings: UserSettings,
    onAddCustomerClick: () -> Unit,
    onOpenCustomers: () -> Unit,
    onOpenCustomerDetail: (Long) -> Unit,
    onOpenReports: () -> Unit,
    onOpenPaywall: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 100.dp)
    ) {
        // Hero Header Band
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(TealDeepest, TealDark, TealPrimary)
                        ),
                        shape = RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = settings.shopName,
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "ملخص الذمم والتحصيلات",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFCCFBF1)
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        PremiumStatusChip(
                            isPremium = settings.isPremiumActive,
                            customerCount = metrics.totalCustomers,
                            freeLimit = AppPreferences.FREE_CUSTOMER_LIMIT,
                            onClick = onOpenPaywall
                        )
                    }

                    Spacer(Modifier.height(22.dp))

                    // Total Outstanding Debts Card Inside Hero
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.13f)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "إجمالي الديون المستحقة حالياً",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFCCFBF1)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = Formatters.money(metrics.totalOutstanding, settings.currency),
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                HeroQuickAction(
                                    icon = Icons.Default.PersonAdd,
                                    label = "إضافة عميل",
                                    accent = true,
                                    testTag = "hero_add_customer_btn",
                                    onClick = onAddCustomerClick,
                                    modifier = Modifier.weight(1f)
                                )
                                HeroQuickAction(
                                    icon = Icons.Default.BarChart,
                                    label = "التقارير",
                                    accent = false,
                                    testTag = "hero_reports_btn",
                                    onClick = onOpenReports,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // KPI Grid (2x2)
        item {
            Spacer(Modifier.height(16.dp))
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricKpiCard(
                        title = "تحصيل اليوم",
                        value = Formatters.money(metrics.collectedToday, settings.currency),
                        icon = Icons.Default.Payments,
                        iconTint = StatusPaid,
                        iconBg = StatusPaid.copy(alpha = 0.14f),
                        modifier = Modifier.weight(1f)
                    )
                    MetricKpiCard(
                        title = "تحصيل الشهر",
                        value = Formatters.money(metrics.collectedMonth, settings.currency),
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        iconTint = TealPrimary,
                        iconBg = TealPrimary.copy(alpha = 0.14f),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricKpiCard(
                        title = "ديون متأخرة (${metrics.overdueCustomersCount})",
                        value = Formatters.money(metrics.overdueTotal, settings.currency),
                        icon = Icons.Default.Warning,
                        iconTint = StatusOverdue,
                        iconBg = StatusOverdue.copy(alpha = 0.14f),
                        modifier = Modifier.weight(1f),
                        onClick = onOpenCustomers
                    )
                    MetricKpiCard(
                        title = "إجمالي العملاء",
                        value = "${metrics.totalCustomers}",
                        subtitle = "${metrics.shopCustomersCount} محل • ${metrics.pharmacyPatientsCount} صيدلية",
                        icon = Icons.Default.Groups,
                        iconTint = GoldAccent,
                        iconBg = GoldAccent.copy(alpha = 0.16f),
                        modifier = Modifier.weight(1f),
                        onClick = onOpenCustomers
                    )
                }
            }
        }

        // Medicine Expiry Alerts Card (within 30 days) — always visible on Home
        item {
            Spacer(Modifier.height(16.dp))
            ExpiringMedicinesCard(
                alerts = metrics.expiringMedicines,
                onCustomerClick = onOpenCustomerDetail,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        // Empty State when brand new (no customers yet)
        if (metrics.totalCustomers == 0) {
            item {
                Spacer(Modifier.height(16.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    EmptyStateView(
                        imageRes = R.drawable.img_empty_customers,
                        title = "ابدأ بتسجيل أول عميل الآن",
                        subtitle = "أضف عملاء المحل أو مرضى الصيدلية، سجّل الأصناف والدفعات وتابع الديون المتأخرة بكل سهولة بدون إنترنت.",
                        actionLabel = "إضافة أول عميل",
                        onAction = onAddCustomerClick,
                        actionTestTag = "dashboard_empty_add_customer"
                    )
                }
            }
        } else {

            // Top Debtors Chart
            item {
                Spacer(Modifier.height(18.dp))
                TopDebtorsChartCard(
                    topDebtors = metrics.topDebtors,
                    currency = settings.currency,
                    onCustomerClick = onOpenCustomerDetail,
                    onSeeAll = onOpenCustomers,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            // Recent Payments
            if (metrics.recentPayments.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(18.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "آخر الدفعات المستلمة",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(10.dp))
                            metrics.recentPayments.take(5).forEach { (payment, customerName) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onOpenCustomerDetail(payment.customerId) }
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(StatusPaid.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Payments,
                                            contentDescription = null,
                                            tint = StatusPaid,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = customerName,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${payment.methodEnum.labelAr} • ${Formatters.date(payment.createdAt)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "+${Formatters.money(payment.amount, settings.currency)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = StatusPaid,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroQuickAction(
    icon: ImageVector,
    label: String,
    accent: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(48.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(14.dp),
        color = if (accent) GoldAccent else Color.White.copy(alpha = 0.18f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (accent) Color(0xFF2B1A00) else Color.White,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (accent) Color(0xFF2B1A00) else Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MetricKpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.then(
            if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
        ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TopDebtorsChartCard(
    topDebtors: List<CustomerSummary>,
    currency: String,
    onCustomerClick: (Long) -> Unit,
    onSeeAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "أعلى العملاء مديونية",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(onClick = onSeeAll) {
                    Text("عرض الكل")
                }
            }
            if (topDebtors.isEmpty()) {
                Text(
                    text = "رائع! لا توجد ذمم متبقية على العملاء حالياً.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = StatusPaid,
                    modifier = Modifier.padding(vertical = 12.dp)
                )
            } else {
                val maxBalance = topDebtors.maxOf { it.balance }.coerceAtLeast(1.0)
                val primaryColor = MaterialTheme.colorScheme.primary
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                Spacer(Modifier.height(6.dp))
                topDebtors.forEachIndexed { index, summary ->
                    val ratio = (summary.balance / maxBalance).toFloat().coerceIn(0.05f, 1f)
                    val barColor = if (summary.isOverdue) StatusOverdue else if (index == 0) GoldAccent else primaryColor
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onCustomerClick(summary.customer.id) }
                            .padding(vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CustomerAvatar(
                                name = summary.customer.name,
                                photoUri = summary.customer.photoUri,
                                customerType = summary.customer.typeEnum,
                                size = 34.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = summary.customer.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = Formatters.money(summary.balance, currency),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (summary.isOverdue) StatusOverdue else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                        ) {
                            drawRoundRect(
                                color = trackColor,
                                topLeft = Offset.Zero,
                                size = size,
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                            val barWidth = size.width * ratio
                            drawRoundRect(
                                color = barColor,
                                topLeft = Offset(size.width - barWidth, 0f),
                                size = Size(barWidth, size.height),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpiringMedicinesCard(
    alerts: List<ExpiringMedicineAlert>,
    onCustomerClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("home_expiry_alerts_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (alerts.isNotEmpty()) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.MedicalServices,
                        contentDescription = null,
                        tint = if (alerts.any { it.isExpired }) StatusOverdue else GoldAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "تنبيهات صلاحية الأدوية (خلال 30 يوماً)",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (alerts.isEmpty()) "متابعة تلقائية لأدوية مرضى الصيدلية"
                            else "يوجد ${alerts.size} أصناف تقترب صلاحيتها من الانتهاء",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (alerts.isEmpty()) StatusPaid.copy(alpha = 0.14f)
                    else if (alerts.any { it.isExpired }) StatusOverdue
                    else GoldAccent
                ) {
                    Text(
                        text = "${alerts.size}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (alerts.isEmpty()) StatusPaid else Color.White,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            if (alerts.isEmpty()) {
                Text(
                    text = "لا توجد أدوية تنتهي صلاحيتها خلال 30 يوماً حالياً. عند تسجيل دواء بتاريخ انتهاء في فاتورة صيدلية سيظهر التنبيه هنا تلقائياً.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                alerts.take(5).forEach { alert ->
                    val daysLeft = Formatters.daysRemaining(alert.expiryDate)
                    val badgeText = when {
                        alert.isExpired -> "منتهي"
                        daysLeft <= 0L -> "ينتهي اليوم"
                        else -> "خلال $daysLeft يوم"
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onCustomerClick(alert.customerId) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = alert.itemName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "المريض: ${alert.customerName} • الانتهاء: ${Formatters.date(alert.expiryDate)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (alert.isExpired) StatusOverdue else GoldAccent
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
