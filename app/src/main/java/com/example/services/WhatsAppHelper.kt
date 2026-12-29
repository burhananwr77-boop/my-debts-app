package com.example.services

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.net.URLEncoder

object WhatsAppHelper {

    fun buildReminderMessage(
        shopName: String,
        customerName: String,
        remainingBalance: Double,
        currency: String,
        nearestDueDate: Long?,
        isOverdue: Boolean
    ): String {
        val amountText = Formatters.money(remainingBalance, currency)
        val dueLine = when {
            nearestDueDate != null && isOverdue ->
                "\nعلماً بأن تاريخ الاستحقاق قد مضى (${Formatters.date(nearestDueDate)})."
            nearestDueDate != null ->
                "\nتاريخ الاستحقاق: ${Formatters.date(nearestDueDate)}."
            else -> ""
        }
        return buildString {
            append("السلام عليكم ورحمة الله وبركاته أخي الكريم ")
            append(customerName)
            append(" 🌿\n")
            append("نود تذكيركم بلطف بأن الرصيد المتبقي عليكم لدى «")
            append(shopName)
            append("» هو:\n")
            append("💰 ")
            append(amountText)
            append(dueLine)
            append("\nشاكرين لكم حسن تعاملكم ووفائكم الدائم.\nدمتم بخير.")
        }
    }

    fun sendReminder(
        context: Context,
        phone: String,
        defaultCountryCode: String,
        message: String
    ) {
        val normalized = Formatters.normalizePhoneForWhatsApp(phone, defaultCountryCode)
        val encoded = URLEncoder.encode(message, "UTF-8")

        if (normalized.isNotEmpty()) {
            val whatsappUri = Uri.parse("https://api.whatsapp.com/send?phone=$normalized&text=$encoded")
            val intent = Intent(Intent.ACTION_VIEW, whatsappUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val launched = runCatching {
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) return
        }

        // Fallback to standard share chooser if phone missing or WhatsApp unavailable
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(shareIntent, "مشاركة رسالة التذكير عبر")
            .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        runCatching {
            context.startActivity(chooser)
        }.onFailure {
            Toast.makeText(context, "لا يوجد تطبيق متاح لمشاركة الرسالة", Toast.LENGTH_SHORT).show()
        }
    }

    fun buildCustomerStatementText(
        shopName: String,
        shopPhone: String,
        currency: String,
        detail: com.example.data.repository.CustomerDetailData
    ): String {
        return buildString {
            append("📋 *كشف حساب عميل — $shopName*\n")
            if (shopPhone.isNotBlank()) append("📞 هاتف المتجر: $shopPhone\n")
            append("📅 التاريخ: ${Formatters.date(System.currentTimeMillis())}\n")
            append("━━━━━━━━━━━━━━\n")
            append("👤 العميل: ${detail.customer.name} (${detail.customer.typeEnum.labelAr})\n")
            if (detail.customer.phone.isNotBlank()) append("📱 الهاتف: ${detail.customer.phone}\n")
            append("\n📊 *ملخص الحساب:*\n")
            append("• إجمالي الديون: ${Formatters.money(detail.totalDebt, currency)}\n")
            append("• إجمالي المدفوعات: ${Formatters.money(detail.totalPaid, currency)}\n")
            append("• *الرصيد المتبقي: ${Formatters.money(detail.balance, currency)}*\n")

            if (detail.debtsWithItems.isNotEmpty()) {
                append("\n🧾 *تفاصيل الديون:*\n")
                detail.debtsWithItems.take(15).forEach { dwi ->
                    val status = when {
                        dwi.debt.isPaid -> "مدفوع"
                        dwi.debt.isOverdue() -> "متأخر"
                        else -> "متبقي ${Formatters.money(dwi.debt.remainingAmount, currency)}"
                    }
                    append("- ${Formatters.date(dwi.debt.createdAt)}: ${Formatters.money(dwi.debt.totalAmount, currency)} ($status)\n")
                    dwi.items.forEach { item ->
                        val exp = item.expiryDate?.let { " | صلاحية: ${Formatters.date(it)}" }.orEmpty()
                        append("   • ${item.name} (${Formatters.quantity(item.quantity)} × ${Formatters.money(item.unitPrice)})$exp\n")
                    }
                }
            }

            if (detail.payments.isNotEmpty()) {
                append("\n✅ *سجل الدفعات:*\n")
                detail.payments.take(15).forEach { p ->
                    val note = if (p.note.isNotBlank()) " (${p.note})" else ""
                    append("- ${Formatters.date(p.createdAt)}: +${Formatters.money(p.amount, currency)} • ${p.methodEnum.labelAr}$note\n")
                }
            }
            append("━━━━━━━━━━━━━━\n")
            append("تم الإنشاء عبر تطبيق دفتر الديون الذكي")
        }
    }

    fun shareTextStatement(context: Context, text: String, subject: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(shareIntent, "مشاركة كشف الحساب عبر واتساب أو تطبيق آخر")
            .apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        runCatching {
            context.startActivity(chooser)
        }.onFailure {
            Toast.makeText(context, "لا يوجد تطبيق متاح للمشاركة", Toast.LENGTH_SHORT).show()
        }
    }

    fun dialCustomer(context: Context, phone: String) {
        if (phone.isBlank()) {
            Toast.makeText(context, "لا يوجد رقم هاتف مسجل لهذا العميل", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${phone.trim()}")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }
}
