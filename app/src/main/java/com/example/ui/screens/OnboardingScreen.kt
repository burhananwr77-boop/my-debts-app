package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldOnContainer
import com.example.ui.theme.TealContainer
import com.example.ui.theme.TealDark
import com.example.ui.theme.TealDeepest
import com.example.ui.theme.TealOnContainer
import com.example.ui.theme.TealPrimary
import kotlinx.coroutines.launch

private data class OnboardingPage(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val secondaryIcon: ImageVector? = null,
    val badge: String,
    val bullets: List<String>
)

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit
) {
    val pages = listOf(
        OnboardingPage(
            title = "مصمم للصيدليات والمحلات التجارية",
            subtitle = "أدر حسابات عملائك ومرضى الصيدلية بكل احترافية ودون الحاجة للإنترنت.",
            icon = Icons.Default.Storefront,
            secondaryIcon = Icons.Default.MedicalServices,
            badge = "إدارة شاملة",
            bullets = listOf(
                "تسجيل الديون بتفاصيل الأصناف والكميات والأسعار",
                "تصنيف مخصص لعملاء المحلات ومرضى الصيدلية",
                "تذكير سريع عبر واتساب وكشوفات PDF جاهزة"
            )
        ),
        OnboardingPage(
            title = "تنبيهات صلاحية الأدوية والديون",
            subtitle = "لا تفوّت أي تاريخ انتهاء دواء أو موعد استحقاق دين بفضل المتابعة اليومية.",
            icon = Icons.Default.MedicalServices,
            badge = "تنبيهات ذكية",
            bullets = listOf(
                "بطاقة تنبيهات على الشاشة الرئيسية للأدوية التي تنتهي خلال 30 يوماً",
                "تحديد تاريخ الصلاحية لكل دواء عند تسجيل الدين",
                "إشعارات تلقائية يومياً الساعة 9 صباحاً"
            )
        ),
        OnboardingPage(
            title = "نسخ احتياطي Google Drive وتصدير Excel",
            subtitle = "احفظ بياناتك بأمان واستخرج تقارير مالية منظمة في ثوانٍ.",
            icon = Icons.Default.CloudUpload,
            secondaryIcon = Icons.Default.TableChart,
            badge = "أمان البيانات",
            bullets = listOf(
                "نسخ احتياطي واستعادة عبر Google Drive أو ملف JSON محلي",
                "تصدير تقارير Excel عربية متعددة الأوراق",
                "مشاركة ملخص الحساب وكشوفات PDF بضغطة زر"
            )
        ),
        OnboardingPage(
            title = "قفل PIN وبصمة الإصبع لحماية خصوصيتك",
            subtitle = "دفتر حساباتك محمي بالكامل ولا يطّلع عليه أحد غيرك.",
            icon = Icons.Default.Lock,
            badge = "حماية وخصوصية",
            bullets = listOf(
                "قفل التطبيق برمز PIN مشفّر من 4 أرقام",
                "دعم فتح التطبيق ببصمة الإصبع بسرعة وأمان",
                "كافة بياناتك محفوظة على جهازك أولاً بدون إنترنت"
            )
        )
    )

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == pages.lastIndex

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(TealDeepest, TealDark, MaterialTheme.colorScheme.background, MaterialTheme.colorScheme.background)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        // Top Skip Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "دفتر الديون الذكي",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            TextButton(
                onClick = onFinish,
                modifier = Modifier.testTag("onboarding_skip_btn")
            ) {
                Text(
                    text = "تخطي",
                    color = Color(0xFFCCFBF1),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }

        // Pager
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) { pageIndex ->
            val page = pages[pageIndex]
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Visual Icon Medallion
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.size(132.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = page.icon,
                                contentDescription = page.title,
                                tint = GoldAccent,
                                modifier = Modifier.size(if (page.secondaryIcon != null) 46.dp else 62.dp)
                            )
                            if (page.secondaryIcon != null) {
                                Spacer(Modifier.width(8.dp))
                                Icon(
                                    imageVector = page.secondaryIcon,
                                    contentDescription = null,
                                    tint = Color(0xFFCCFBF1),
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = GoldContainer
                ) {
                    Text(
                        text = page.badge,
                        style = MaterialTheme.typography.labelMedium,
                        color = GoldOnContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = page.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = page.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(20.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        page.bullets.forEach { bullet ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(TealContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "✓",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TealOnContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = bullet,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // Page Indicators
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(pages.size) { idx ->
                val selected = idx == pagerState.currentPage
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .height(8.dp)
                        .width(if (selected) 26.dp else 8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (selected) TealPrimary else MaterialTheme.colorScheme.outline)
                )
            }
        }

        // Bottom CTA
        Button(
            onClick = {
                if (isLastPage) {
                    onFinish()
                } else {
                    scope.launch {
                        pagerState.animateScrollToPage(pagerState.currentPage + 1)
                    }
                }
            },
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isLastPage) GoldAccent else TealPrimary,
                contentColor = if (isLastPage) GoldOnContainer else Color.White
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("onboarding_next_btn")
        ) {
            Text(
                text = if (isLastPage) "ابدأ استخدام التطبيق" else "التالي",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            if (!isLastPage) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
