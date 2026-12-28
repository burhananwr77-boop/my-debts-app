package com.example.ui.screens

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.DebtItemEntity
import com.example.data.repository.DraftDebtItem
import com.example.services.Formatters
import java.util.Calendar
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddDebtSheet(
    isPharmacy: Boolean,
    currency: String,
    defaultOverdueDays: Int,
    onDismiss: () -> Unit,
    onSave: (
        items: List<DebtItemEntity>,
        manualTotal: Double?,
        dueDate: Long?,
        notes: String
    ) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var itemizedMode by remember { mutableStateOf(true) }
    var manualTotalText by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var dueDateMillis by remember {
        mutableStateOf<Long?>(System.currentTimeMillis() + TimeUnit.DAYS.toMillis(defaultOverdueDays.toLong()))
    }
    val draftItems = remember { mutableStateListOf(DraftDebtItem()) }

    fun pickDate(initial: Long?, onPicked: (Long) -> Unit) {
        val cal = Calendar.getInstance().apply {
            if (initial != null) timeInMillis = initial
        }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                val picked = Calendar.getInstance().apply {
                    set(year, month, day, 23, 59, 0)
                }.timeInMillis
                onPicked(picked)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    val computedTotal = if (itemizedMode) {
        draftItems.sumOf { d ->
            val q = d.quantity.toDoubleOrNull() ?: 0.0
            val p = d.unitPrice.toDoubleOrNull() ?: 0.0
            q * p
        }
    } else {
        manualTotalText.toDoubleOrNull() ?: 0.0
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = if (isPharmacy) "تسجيل وصفة / دين دواء" else "تسجيل دين جديد",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = itemizedMode,
                    onClick = { itemizedMode = true },
                    label = { Text(if (isPharmacy) "قائمة أدوية" else "تفصيل بالأصناف") }
                )
                FilterChip(
                    selected = !itemizedMode,
                    onClick = { itemizedMode = false },
                    label = { Text("مبلغ إجمالي سريع") }
                )
            }

            Spacer(Modifier.height(12.dp))

            if (itemizedMode) {
                draftItems.forEachIndexed { index, item ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isPharmacy) "دواء رقم ${index + 1}" else "صنف رقم ${index + 1}",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                if (draftItems.size > 1) {
                                    IconButton(onClick = { draftItems.removeAt(index) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "إزالة الصنف")
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = item.name,
                                onValueChange = { draftItems[index] = item.copy(name = it) },
                                label = { Text(if (isPharmacy) "اسم الدواء *" else "اسم المنتج / الصنف *") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("debt_item_name_$index")
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = item.quantity,
                                    onValueChange = { draftItems[index] = item.copy(quantity = it) },
                                    label = { Text("الكمية") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(0.9f)
                                )
                                OutlinedTextField(
                                    value = item.unitPrice,
                                    onValueChange = { draftItems[index] = item.copy(unitPrice = it) },
                                    label = { Text("سعر الوحدة ($currency)") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .testTag("debt_item_price_$index")
                                )
                            }
                            if (isPharmacy) {
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        pickDate(item.expiryDate) { picked ->
                                            draftItems[index] = item.copy(expiryDate = picked)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.Default.MedicalServices, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        item.expiryDate?.let { "تاريخ الانتهاء: ${Formatters.date(it)}" }
                                            ?: "تحديد تاريخ انتهاء الصلاحية (تذكير)"
                                    )
                                }
                            }
                        }
                    }
                }
                OutlinedButton(
                    onClick = { draftItems.add(DraftDebtItem()) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("add_another_item_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (isPharmacy) "إضافة دواء آخر" else "إضافة صنف آخر")
                }
            } else {
                OutlinedTextField(
                    value = manualTotalText,
                    onValueChange = { manualTotalText = it },
                    label = { Text("المبلغ الإجمالي ($currency) *") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("debt_manual_total_input")
                )
            }

            Spacer(Modifier.height(12.dp))

            // Due Date Picker
            OutlinedButton(
                onClick = { pickDate(dueDateMillis) { dueDateMillis = it } },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(Icons.Default.CalendarMonth, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("تاريخ الاستحقاق: ${Formatters.date(dueDateMillis)}")
            }

            Spacer(Modifier.height(10.dp))

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("ملاحظات (اختياري)") },
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(14.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "إجمالي الدين:",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = Formatters.money(computedTotal, currency),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = {
                    val itemsToSave = if (itemizedMode) {
                        draftItems.mapNotNull { d ->
                            val price = d.unitPrice.toDoubleOrNull() ?: return@mapNotNull null
                            val qty = d.quantity.toDoubleOrNull()?.takeIf { it > 0 } ?: 1.0
                            val name = d.name.trim().ifEmpty { if (isPharmacy) "دواء" else "صنف" }
                            if (price <= 0.0) return@mapNotNull null
                            DebtItemEntity(
                                debtId = 0,
                                name = name,
                                quantity = qty,
                                unitPrice = price,
                                expiryDate = d.expiryDate
                            )
                        }
                    } else {
                        emptyList()
                    }
                    val manual = if (!itemizedMode) manualTotalText.toDoubleOrNull() else null
                    onSave(itemsToSave, manual, dueDateMillis, notes)
                },
                enabled = computedTotal > 0.0,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_debt_button")
            ) {
                Text("حفظ الدين", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
