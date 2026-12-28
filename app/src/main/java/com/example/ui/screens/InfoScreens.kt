package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.BundledImage
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.TealDark

@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        InfoTopBar(title = "سياسة الخصوصية", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                PolicyCard(
                    title = "1. التخزين المحلي والخصوصية الكاملة",
                    body = "يعمل تطبيق «دفتر الديون الذكي» بنظام العمل دون إنترنت أولاً (Offline-First). تُحفظ جميع بيانات العملاء، الديون، الأصناف، تواريخ الصلاحية، والدفعات داخل قاعدة بيانات محلية مشفّرة نسبياً ضمن مساحة التطبيق على جهازك فقط، ولا يتم إرسال أي بيانات مالية إلى أي خادم خارجي."
                )
            }
            item {
                PolicyCard(
                    title = "2. الصلاحيات المستخدمة",
                    body = "• الإشعارات (POST_NOTIFICATIONS): لإرسال تذكيرات يومية الساعة 9 صباحاً بالديون المتأخرة والأدوية القريبة من الانتهاء.\n• البصمة (USE_BIOMETRIC): لحماية التطبيق محلياً عند تفعيلك لخيار القفل.\n• اختيار الصور: يستخدم التطبيق أداة Android Photo Picker الرسمية بدون طلب صلاحيات الوصول الكامل للصور أو التخزين.\n• الإنترنت: يُستخدم فقط عند التحقق من اشتراكات Google Play أو فتح تطبيق واتساب."
                )
            }
            item {
                PolicyCard(
                    title = "3. النسخ الاحتياطي والمشاركة",
                    body = "عند تصدير كشف حساب PDF أو ملف Excel أو نسخة احتياطية JSON، فأنت تتحكم بالكامل في المكان الذي تحفظ فيه الملف (جهازك أو Google Drive الخاص بك) أو الشخص الذي تشاركه معه."
                )
            }
            item {
                PolicyCard(
                    title = "4. الاشتراكات والمدفوعات",
                    body = "تتم معالجة الاشتراكات الدولية بأمان عبر نظام الفوترة الرسمي Google Play Billing، ولا يحتفظ التطبيق بأي معلومات لبطاقاتك البنكية."
                )
            }
            item {
                PolicyCard(
                    title = "5. التواصل والدعم",
                    body = "لأي استفسارات تتعلق بالخصوصية أو البيانات أو التفعيل داخل اليمن، يمكنك التواصل مع فريق «برهان للبرمجيات»."
                )
            }
        }
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        InfoTopBar(title = "عن التطبيق", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Spacer(Modifier.height(10.dp))
                BundledImage(
                    resId = R.drawable.img_app_icon_art,
                    contentDescription = "شعار التطبيق",
                    modifier = Modifier
                        .size(104.dp)
                        .clip(RoundedCornerShape(26.dp))
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "دفتر الديون الذكي",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Smart Debt Notebook • الإصدار 2.0.0",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "لماذا صُمم هذا التطبيق؟",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TealDark
                        )
                        Text(
                            text = "صُمم دفتر الديون الذكي خصيصاً لأصحاب المحلات التجارية والبقالات والصيدليات في اليمن والعالم العربي، ليجمع بين سهولة الدفتر الورقي وقوة الأنظمة المحاسبية الحديثة مع العمل الكامل دون إنترنت.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "المطور",
                            style = MaterialTheme.typography.titleSmall,
                            color = GoldAccent,
                            fontWeight = FontWeight.Bold
                        )
                        Text("برهان للبرمجيات (Burhan Software)", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "الحزمة: com.burhan.smartdebt",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoTopBar(title: String, onBack: () -> Unit) {
    Surface(
        color = TealDark,
        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "رجوع", tint = Color.White)
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PolicyCard(title: String, body: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
