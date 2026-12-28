package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import com.example.services.BiometricHelper
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.TealDark
import com.example.ui.theme.TealDeepest
import com.example.ui.theme.TealPrimary

@Composable
fun PinLockScreen(
    biometricEnabled: Boolean,
    onVerifyPin: (String) -> Boolean,
    onBiometricSuccess: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? FragmentActivity
    var entered by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val canUseBiometric = remember(biometricEnabled, context) {
        biometricEnabled && activity != null && BiometricHelper.isAvailable(context)
    }

    LaunchedEffect(canUseBiometric) {
        if (canUseBiometric && activity != null) {
            BiometricHelper.authenticate(
                activity = activity,
                onSuccess = onBiometricSuccess,
                onError = { errorMessage = it }
            )
        }
    }

    fun onDigit(d: String) {
        if (entered.length >= 4) return
        errorMessage = null
        val updated = entered + d
        entered = updated
        if (updated.length == 4) {
            val ok = onVerifyPin(updated)
            if (!ok) {
                errorMessage = "رمز PIN غير صحيح. حاول مرة أخرى."
                entered = ""
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(TealDeepest, TealDark, TealPrimary)))
            .padding(horizontal = 28.dp, vertical = 40.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = "مقفل",
                    tint = GoldAccent,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = "أدخل رمز القفل PIN",
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "بيانات عملائك محمية بالكامل",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFCCFBF1)
            )
            Spacer(Modifier.height(26.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                repeat(4) { idx ->
                    val filled = idx < entered.length
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(if (filled) GoldAccent else Color.Transparent)
                            .border(2.dp, if (filled) GoldAccent else Color.White.copy(alpha = 0.65f), CircleShape)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = errorMessage ?: " ",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFFCA5A5)
            )
            Spacer(Modifier.height(24.dp))

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9")
            )
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        row.forEach { digit ->
                            PinKeyButton(
                                label = digit,
                                onClick = { onDigit(digit) }
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    if (canUseBiometric && activity != null) {
                        Surface(
                            modifier = Modifier
                                .size(70.dp)
                                .clip(CircleShape)
                                .clickable {
                                    BiometricHelper.authenticate(
                                        activity = activity,
                                        onSuccess = onBiometricSuccess,
                                        onError = { errorMessage = it }
                                    )
                                }
                                .testTag("pin_biometric_btn"),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Fingerprint,
                                    contentDescription = "فتح بالبصمة",
                                    tint = GoldAccent,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.size(70.dp))
                    }
                    PinKeyButton(label = "0", onClick = { onDigit("0") })
                    Surface(
                        modifier = Modifier
                            .size(70.dp)
                            .clip(CircleShape)
                            .clickable {
                                if (entered.isNotEmpty()) {
                                    entered = entered.dropLast(1)
                                    errorMessage = null
                                }
                            }
                            .testTag("pin_backspace_btn"),
                        color = Color.White.copy(alpha = 0.1f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = "مسح رقم",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PinKeyButton(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .size(70.dp)
            .clip(RoundedCornerShape(35.dp))
            .clickable(onClick = onClick)
            .testTag("pin_key_$label"),
        color = Color.White.copy(alpha = 0.16f)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
