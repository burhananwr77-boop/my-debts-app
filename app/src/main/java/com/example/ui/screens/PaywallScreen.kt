package com.example.ui.screens

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.AppPreferences
import com.example.data.preferences.UserSettings
import com.example.services.BillingManager
import com.example.services.BillingUiState
import com.example.services.Formatters
import com.example.ui.components.BundledImage
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldOnContainer
import com.example.ui.theme.StatusPaid
import com.example.ui.theme.TealDark
import com.example.ui.theme.TealPrimary

private data class PlanOption(
    val productId: String,
    val title: String,
    val priceFallback: String,
    val subtitle: String,
    val badge: String? = null
)

@Composable
fun PaywallScreen(
    settings: UserSettings,
    customerCount: Int,
    billingState: BillingUiState,
    onBack: () -> Unit,
    onPurchase: (Activity, String) -> Unit,
    onRestorePurchases: () -> Unit,
    onRedeemCode: (String) -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity

    val plans = remember(billingState.products) {
        listOf(
            PlanOption(
                productId = BillingManager.PRODUCT_YEARLY,
                title = "الباقة السنوية",
                priceFallback = billingState.products[BillingManager.PRODUCT_YEARLY]
                    ?.subscriptionOfferDetails?.firstOrNull()?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice
                    ?: "$19.99 / سنة",
                subtitle = "وفّر أكثر من 44% مقارنة بالاشتراك الشهري",
                badge = "الأكثر توفيراً"
            ),
            PlanOption(
                productId = BillingManager.PRODUCT_MONTHLY,
                title = "الباقة الشهرية",
                priceFallback = billingState.products[BillingManager.PRODUCT_MONTHLY]
                    ?.subscriptionOfferDetails?.firstOrNull()?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice
                    ?: "$2.99 / شهر",
                subtitle = "مرونة كاملة وإلغاء في أي وقت"
            ),
            PlanOption(
                productId = BillingManager.PRODUCT_LIFETIME,
                title = "مدى الحياة",
                priceFallback = billingState.products[BillingManager.PRODUCT_LIFETIME]
                    ?.oneTimePurchaseOfferDetails?.formattedPrice
                    ?: "$39.99 مرة واحدة",
                subtitle = "ادفع مرة واحدة وامتلك كافة الميزات للأبد",
                badge = "قيمة ممتازة"
            )
        )
    }

    var selectedPlanId by remember { mutableStateOf(BillingManager.PRODUCT_YEARLY) }
    var activationCode by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 36.dp)
    ) {
        // Hero Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
            ) {
                BundledImage(
                    resId = R.drawable.img_paywall_hero,
                    contentDescription = "الترقية إلى الباقة الاحترافية",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.72f))
                            )
                        )
                )
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .statusBarsPadding()
                        .padding(8.dp)
                        .align(Alignment.TopStart)
                        .testTag("paywall_back_btn")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "رجوع",
                        tint = Color.White
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            tint = GoldAccent,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "دفتر الديون الذكي الاحترافي",
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (settings.isPremiumActive) {
                            "أنت مشترك حالياً في: ${settings.premiumPlan.labelAr}" +
                                if (settings.premiumExpiresAt > 0L) " (حتى ${Formatters.date(settings.premiumExpiresAt)})" else ""
                        } else {
                            "استخدمت $customerCount من أصل ${AppPreferences.FREE_CUSTOMER_LIMIT} عملاء في الباقة المجانية"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFCCFBF1)
                    )
                }
            }
        }

        // Features List
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "مميزات الباقة الاحترافية:",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    listOf(
                        "عملاء ومرضى صيدلية غير محدودين",
                        "تصدير كشوفات حساب PDF عربية احترافية",
                        "تصدير تقارير Excel كاملة متعددة الصفحات",
                        "رسائل تذكير واتساب تلقائية بنقرة واحدة",
                        "نسخ احتياطي واستعادة عبر Google Drive والملفات المحلية",
                        "تنبيهات يومية للديون المتأخرة وصلاحية الأدوية"
                    ).forEach { feature ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = StatusPaid,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(text = feature, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        // Plan Selector Cards
        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                plans.forEach { plan ->
                    val selected = plan.productId == selectedPlanId
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedPlanId = plan.productId }
                            .testTag("plan_card_${plan.productId}"),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) GoldAccent else MaterialTheme.colorScheme.outline
                        ),
                        colors = CardDefaults.cardColors(
                            containerColor = if (selected) GoldContainer.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = plan.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (plan.badge != null) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = GoldAccent
                                        ) {
                                            Text(
                                                text = plan.badge,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color(0xFF2B1A00),
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = plan.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = plan.priceFallback,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TealDark
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                Button(
                    onClick = {
                        if (activity != null) {
                            onPurchase(activity, selectedPlanId)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = GoldOnContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("paywall_subscribe_btn")
                ) {
                    Text(
                        text = if (settings.isPremiumActive) "إدارة / ترقية الباقة" else "اشترك الآن عبر Google Play",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                TextButton(
                    onClick = onRestorePurchases,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("استعادة المشتريات السابقة")
                }

                billingState.statusMessage?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        }

        // Manual Activation Code for Yemen
        item {
            Spacer(Modifier.height(14.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, TealPrimary.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Key,
                            contentDescription = null,
                            tint = TealPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "تفعيل بالكود اليدوي (مخصص لليمن)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "إذا لم تتوفر بطاقات الدفع عبر Google Play، يمكنك إدخال كود التفعيل السنوي الخاص بك لتفعيل كافة الميزات لمدة سنة كاملة.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = activationCode,
                        onValueChange = { activationCode = it.uppercase() },
                        label = { Text("كود التفعيل (SD2Y-XXXX-YYYY-ZZZZ)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("activation_code_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { onRedeemCode(activationCode) },
                        enabled = activationCode.trim().length >= 8,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("redeem_code_btn")
                    ) {
                        Text("تفعيل الباقة الاحترافية لمدة سنة")
                    }
                }
            }
        }
    }
}
