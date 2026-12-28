package com.example.services

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.data.local.CustomerEntity
import com.example.data.local.DebtEntity
import com.example.data.local.DebtItemEntity
import com.example.data.local.PaymentEntity
import com.example.data.repository.DebtRepository
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

object BackupManager {

    private const val BACKUP_VERSION = 2

    fun serializeToJson(snapshot: DebtRepository.BackupSnapshot): String {
        val root = JSONObject().apply {
            put("app", "com.burhan.smartdebt")
            put("version", BACKUP_VERSION)
            put("exportedAt", System.currentTimeMillis())

            put("customers", JSONArray().apply {
                snapshot.customers.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("phone", c.phone)
                        put("photoUri", c.photoUri ?: JSONObject.NULL)
                        put("address", c.address)
                        put("customerType", c.customerType)
                        put("notes", c.notes)
                        put("createdAt", c.createdAt)
                    })
                }
            })

            put("debts", JSONArray().apply {
                snapshot.debts.forEach { d ->
                    put(JSONObject().apply {
                        put("id", d.id)
                        put("customerId", d.customerId)
                        put("totalAmount", d.totalAmount)
                        put("paidAmount", d.paidAmount)
                        put("dueDate", d.dueDate ?: JSONObject.NULL)
                        put("notes", d.notes)
                        put("createdAt", d.createdAt)
                    })
                }
            })

            put("items", JSONArray().apply {
                snapshot.items.forEach { i ->
                    put(JSONObject().apply {
                        put("id", i.id)
                        put("debtId", i.debtId)
                        put("name", i.name)
                        put("quantity", i.quantity)
                        put("unitPrice", i.unitPrice)
                        put("expiryDate", i.expiryDate ?: JSONObject.NULL)
                    })
                }
            })

            put("payments", JSONArray().apply {
                snapshot.payments.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("customerId", p.customerId)
                        put("debtId", p.debtId ?: JSONObject.NULL)
                        put("amount", p.amount)
                        put("method", p.method)
                        put("note", p.note)
                        put("createdAt", p.createdAt)
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun parseFromJson(jsonText: String): Result<DebtRepository.BackupSnapshot> = runCatching {
        val root = JSONObject(jsonText)
        val customers = mutableListOf<CustomerEntity>()
        val cArr = root.optJSONArray("customers") ?: JSONArray()
        for (idx in 0 until cArr.length()) {
            val o = cArr.getJSONObject(idx)
            customers += CustomerEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                phone = o.optString("phone", ""),
                photoUri = if (o.isNull("photoUri")) null else o.optString("photoUri"),
                address = o.optString("address", ""),
                customerType = o.optString("customerType", "SHOP"),
                notes = o.optString("notes", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val debts = mutableListOf<DebtEntity>()
        val dArr = root.optJSONArray("debts") ?: JSONArray()
        for (idx in 0 until dArr.length()) {
            val o = dArr.getJSONObject(idx)
            debts += DebtEntity(
                id = o.getLong("id"),
                customerId = o.getLong("customerId"),
                totalAmount = o.getDouble("totalAmount"),
                paidAmount = o.optDouble("paidAmount", 0.0),
                dueDate = if (o.isNull("dueDate")) null else o.optLong("dueDate"),
                notes = o.optString("notes", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }

        val items = mutableListOf<DebtItemEntity>()
        val iArr = root.optJSONArray("items") ?: JSONArray()
        for (idx in 0 until iArr.length()) {
            val o = iArr.getJSONObject(idx)
            items += DebtItemEntity(
                id = o.getLong("id"),
                debtId = o.getLong("debtId"),
                name = o.getString("name"),
                quantity = o.optDouble("quantity", 1.0),
                unitPrice = o.getDouble("unitPrice"),
                expiryDate = if (o.isNull("expiryDate")) null else o.optLong("expiryDate")
            )
        }

        val payments = mutableListOf<PaymentEntity>()
        val pArr = root.optJSONArray("payments") ?: JSONArray()
        for (idx in 0 until pArr.length()) {
            val o = pArr.getJSONObject(idx)
            payments += PaymentEntity(
                id = o.getLong("id"),
                customerId = o.getLong("customerId"),
                debtId = if (o.isNull("debtId")) null else o.optLong("debtId"),
                amount = o.getDouble("amount"),
                method = o.optString("method", "CASH"),
                note = o.optString("note", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }

        DebtRepository.BackupSnapshot(customers, debts, items, payments)
    }

    /**
     * Generates a styled UTF-8 Excel SpreadsheetML (.xls) workbook containing
     * 3 Arabic RTL sheets: العملاء, الديون والأصناف, سجل الدفعات.
     * Opens natively in Microsoft Excel, Google Sheets, and LibreOffice without bloat.
     */
    fun generateExcelXml(snapshot: DebtRepository.BackupSnapshot, currency: String): String {
        val customerById = snapshot.customers.associateBy { it.id }
        val debtById = snapshot.debts.associateBy { it.id }
        val debtTotals = snapshot.debts.groupBy { it.customerId }.mapValues { (_, l) -> l.sumOf { it.totalAmount } }
        val paidTotals = snapshot.payments.groupBy { it.customerId }.mapValues { (_, l) -> l.sumOf { it.amount } }

        fun esc(value: String): String = value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")

        fun cellString(v: String, style: String = "sData") =
            """<Cell ss:StyleID="$style"><Data ss:Type="String">${esc(v)}</Data></Cell>"""

        fun cellNumber(v: Double, style: String = "sData") =
            """<Cell ss:StyleID="$style"><Data ss:Type="Number">$v</Data></Cell>"""

        return buildString {
            append("""<?xml version="1.0" encoding="UTF-8"?>""")
            append("""<?mso-application progid="Excel.Sheet"?>""")
            append("""<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet" xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">""")
            append("""<Styles>""")
            append("""<Style ss:ID="sHeader"><Font ss:Bold="1" ss:Color="#FFFFFF" ss:Size="11"/><Interior ss:Color="#0F766E" ss:Pattern="Solid"/><Alignment ss:Horizontal="Center" ss:Vertical="Center"/></Style>""")
            append("""<Style ss:ID="sData"><Alignment ss:Horizontal="Right" ss:Vertical="Center"/></Style>""")
            append("""</Styles>""")

            // Sheet 1: Customers
            append("""<Worksheet ss:Name="العملاء"><Table>""")
            append("<Row>")
            listOf("المعرف", "الاسم", "النوع", "الهاتف", "العنوان", "إجمالي الدين ($currency)", "المسدد ($currency)", "المتبقي ($currency)").forEach {
                append(cellString(it, "sHeader"))
            }
            append("</Row>")
            snapshot.customers.forEach { c ->
                val tDebt = debtTotals[c.id] ?: 0.0
                val tPaid = paidTotals[c.id] ?: 0.0
                append("<Row>")
                append(cellNumber(c.id.toDouble()))
                append(cellString(c.name))
                append(cellString(c.typeEnum.labelAr))
                append(cellString(c.phone))
                append(cellString(c.address))
                append(cellNumber(tDebt))
                append(cellNumber(tPaid))
                append(cellNumber((tDebt - tPaid).coerceAtLeast(0.0)))
                append("</Row>")
            }
            append("</Table></Worksheet>")

            // Sheet 2: Debts & Items
            append("""<Worksheet ss:Name="الديون والأصناف"><Table>""")
            append("<Row>")
            listOf("رقم الدين", "العميل", "التاريخ", "تاريخ الاستحقاق", "الصنف / الدواء", "الكمية", "السعر", "الإجمالي ($currency)", "تاريخ الصلاحية", "ملاحظات").forEach {
                append(cellString(it, "sHeader"))
            }
            append("</Row>")
            val itemsByDebt = snapshot.items.groupBy { it.debtId }
            snapshot.debts.forEach { d ->
                val cName = customerById[d.customerId]?.name ?: "-"
                val dItems = itemsByDebt[d.id].orEmpty()
                if (dItems.isEmpty()) {
                    append("<Row>")
                    append(cellNumber(d.id.toDouble()))
                    append(cellString(cName))
                    append(cellString(Formatters.date(d.createdAt)))
                    append(cellString(Formatters.date(d.dueDate)))
                    append(cellString("مبلغ إجمالي"))
                    append(cellNumber(1.0))
                    append(cellNumber(d.totalAmount))
                    append(cellNumber(d.totalAmount))
                    append(cellString("-"))
                    append(cellString(d.notes))
                    append("</Row>")
                } else {
                    dItems.forEach { item ->
                        append("<Row>")
                        append(cellNumber(d.id.toDouble()))
                        append(cellString(cName))
                        append(cellString(Formatters.date(d.createdAt)))
                        append(cellString(Formatters.date(d.dueDate)))
                        append(cellString(item.name))
                        append(cellNumber(item.quantity))
                        append(cellNumber(item.unitPrice))
                        append(cellNumber(item.lineTotal))
                        append(cellString(Formatters.date(item.expiryDate)))
                        append(cellString(d.notes))
                        append("</Row>")
                    }
                }
            }
            append("</Table></Worksheet>")

            // Sheet 3: Payments
            append("""<Worksheet ss:Name="سجل الدفعات"><Table>""")
            append("<Row>")
            listOf("المعرف", "العميل", "المبلغ ($currency)", "طريقة الدفع", "التاريخ", "ملاحظة").forEach {
                append(cellString(it, "sHeader"))
            }
            append("</Row>")
            snapshot.payments.forEach { p ->
                val cName = customerById[p.customerId]?.name ?: debtById[p.debtId]?.let { customerById[it.customerId]?.name } ?: "-"
                append("<Row>")
                append(cellNumber(p.id.toDouble()))
                append(cellString(cName))
                append(cellNumber(p.amount))
                append(cellString(p.methodEnum.labelAr))
                append(cellString(Formatters.dateTime(p.createdAt)))
                append(cellString(p.note))
                append("</Row>")
            }
            append("</Table></Worksheet>")

            append("</Workbook>")
        }
    }

    fun shareFile(context: Context, fileName: String, content: String, mimeType: String, title: String) {
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeText(content, Charsets.UTF_8)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, title).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
