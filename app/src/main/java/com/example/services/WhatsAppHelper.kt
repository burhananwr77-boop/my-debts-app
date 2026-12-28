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
